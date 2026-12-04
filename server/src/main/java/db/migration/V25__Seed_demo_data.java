package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 演示数据：为每家门店生成最近 30 天的采购、销售、会员和操作日志。
 * 已存在 DEMO- 前缀数据时直接跳过，保证迁移可重复执行不会重复造数。
 */
public class V25__Seed_demo_data extends BaseJavaMigration {

    private static final String[] SURNAMES = {"王", "李", "张", "刘", "陈", "杨", "赵", "黄"};
    private static final String[] SUPPLIERS = {
            "武汉食品供应链", "江城百货批发", "汉口日用百货", "武昌生鲜配送"
    };

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        if (count(connection, "SELECT COUNT(*) FROM sale_order WHERE order_no LIKE 'DEMO-%'") > 0) {
            return;
        }

        List<StoreRow> stores = loadStores(connection);
        LocalDate today = LocalDate.now();
        for (StoreRow store : stores) {
            List<ProductRow> products = loadProducts(connection, store.id());
            EmployeeRow cashier = loadCashier(connection, store.id());
            if (products.isEmpty() || cashier == null) {
                continue;
            }
            List<MemberRow> members = ensureMembers(connection, store, cashier, products.size());

            // 30 天前先为每种商品入库 50 件，保证后续销售有足够库存
            createPurchase(connection, store, cashier, products, 50,
                    today.minusDays(30).atTime(9, 0), "DEMO-PO-" + store.id() + "-INIT-0");

            for (int offset = 30; offset >= 0; offset--) {
                LocalDate day = today.minusDays(offset);
                if (offset > 0 && offset % 10 == 0) {
                    List<ProductRow> picked = pickProducts(products, offset, 2);
                    createPurchase(connection, store, cashier, picked, 30,
                            day.atTime(9, 30), "DEMO-PO-" + store.id() + "-" + offset);
                }
                for (int sequence = 0; sequence < 2; sequence++) {
                    createSale(connection, store, cashier, products, members, day, sequence);
                }
            }
        }
    }

    private void createPurchase(Connection connection, StoreRow store, EmployeeRow employee,
                                List<ProductRow> products, int quantity, LocalDateTime time,
                                String orderNo) throws SQLException {
        BigDecimal total = BigDecimal.ZERO;
        List<BigDecimal> prices = new ArrayList<>();
        for (ProductRow product : products) {
            BigDecimal price = product.purchasePrice() == null ? BigDecimal.ZERO : product.purchasePrice();
            prices.add(price);
            total = total.add(price.multiply(BigDecimal.valueOf(quantity)));
        }
        total = total.setScale(2, RoundingMode.HALF_UP);

        long orderId = insertAndReturnId(connection,
                "INSERT INTO purchase_order (store_id, order_no, supplier, total_amount, remark, " +
                        "created_by_id, created_by_name, created_by_no, created_at) VALUES (?,?,?,?,?,?,?,?,?)",
                store.id(), orderNo, SUPPLIERS[(int) (store.id() % SUPPLIERS.length)], total,
                "演示采购入库", employee.id(), employee.name(), employee.username(),
                Timestamp.valueOf(time));

        for (int i = 0; i < products.size(); i++) {
            ProductRow product = products.get(i);
            BigDecimal price = prices.get(i);
            BigDecimal amount = price.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);

            execute(connection,
                    "INSERT INTO purchase_order_item (purchase_order_id, product_id, sku, product_name, unit, " +
                            "purchase_price, quantity, amount) VALUES (?,?,?,?,?,?,?,?)",
                    orderId, product.id(), product.sku(), product.name(), product.unit(), price, quantity, amount);

            execute(connection, "UPDATE product SET stock = stock + ? WHERE id = ?", quantity, product.id());
            int stock = currentStock(connection, product.id());
            insertMovement(connection, product.id(), "PURCHASE_IN", quantity, stock, orderNo,
                    "采购入库", time);
        }

        insertLog(connection, store, employee, "采购入库", "新增采购单",
                "采购单 " + orderNo + "，供应商「" + SUPPLIERS[(int) (store.id() % SUPPLIERS.length)]
                        + "」，商品 " + products.size() + " 种，金额 ¥" + total.toPlainString(),
                time);
    }

    private void createSale(Connection connection, StoreRow store, EmployeeRow employee,
                            List<ProductRow> products, List<MemberRow> members,
                            LocalDate day, int sequence) throws SQLException {
        int productCount = products.size();
        int index = Math.floorMod(day.getDayOfMonth() + sequence * 3 + store.id().intValue(), productCount);
        ProductRow first = products.get(index);
        ProductRow second = products.get((index + 3) % productCount);

        int firstQty = 1 + Math.floorMod(day.getDayOfMonth() + sequence, 2);
        int secondQty = 1 + Math.floorMod(day.getDayOfMonth() + sequence + 1, 2);

        BigDecimal total = first.salePrice().multiply(BigDecimal.valueOf(firstQty))
                .add(second.salePrice().multiply(BigDecimal.valueOf(secondQty)))
                .setScale(2, RoundingMode.HALF_UP);

        MemberRow member = null;
        if (!members.isEmpty() && Math.floorMod(day.getDayOfMonth() + sequence, 4) == 0) {
            member = members.get(Math.floorMod(day.getDayOfMonth(), members.size()));
        }
        BigDecimal discount = member == null || member.discount() == null
                ? BigDecimal.ONE : member.discount();
        BigDecimal paid = total.multiply(discount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discountAmount = total.subtract(paid).setScale(2, RoundingMode.HALF_UP);

        boolean balancePay = member != null && sequence == 0;
        BigDecimal balancePaid = balancePay ? paid : BigDecimal.ZERO;
        BigDecimal cashPaid = balancePay ? BigDecimal.ZERO : paid;
        String paymentMethod = balancePay ? "BALANCE" : "CASH";
        String customerName = member == null ? "散客" : member.name();
        String customerPhone = member == null ? null : member.phone();
        LocalDateTime time = day.atTime(10 + sequence * 6, Math.floorMod(day.getDayOfMonth() * 7, 60));
        String orderNo = "DEMO-SO-" + store.id() + "-" + day + "-" + sequence;

        long orderId = insertAndReturnId(connection,
                "INSERT INTO sale_order (store_id, order_no, member_id, customer_name, customer_phone, " +
                        "employee_id, total_amount, discount_amount, paid_amount, balance_paid, cash_paid, " +
                        "cash_change, cashier_name, cashier_no, payment_method, status, created_at) " +
                        "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                store.id(), orderNo, member == null ? null : member.id(), customerName, customerPhone,
                employee.id(), total, discountAmount, paid, balancePaid, cashPaid, BigDecimal.ZERO,
                employee.name(), employee.username(), paymentMethod, "PAID", Timestamp.valueOf(time));

        insertSaleItem(connection, orderId, first, firstQty, time, orderNo);
        insertSaleItem(connection, orderId, second, secondQty, time, orderNo);

        if (member != null) {
            execute(connection, "UPDATE member SET balance = balance - ? WHERE id = ?", balancePaid, member.id());
        }
        insertLog(connection, store, employee, "收银台",
                member == null ? "普通结算" : "会员支付",
                (member == null ? "应收 ¥" : "会员「" + member.name() + "」，应收 ¥")
                        + paid.toPlainString() + (balancePay ? "，余额支付" : "，现金支付"),
                time);
    }

    private void insertSaleItem(Connection connection, long orderId, ProductRow product, int quantity,
                                LocalDateTime time, String orderNo) throws SQLException {
        BigDecimal amount = product.salePrice().multiply(BigDecimal.valueOf(quantity))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal cost = product.purchasePrice() == null ? BigDecimal.ZERO : product.purchasePrice();
        execute(connection,
                "INSERT INTO sale_order_item (sale_order_id, product_id, sku, product_name, unit, " +
                        "unit_price, purchase_price, quantity, amount) VALUES (?,?,?,?,?,?,?,?,?)",
                orderId, product.id(), product.sku(), product.name(), product.unit(),
                product.salePrice(), cost, quantity, amount);

        execute(connection, "UPDATE product SET stock = stock - ? WHERE id = ?", quantity, product.id());
        int stock = currentStock(connection, product.id());
        insertMovement(connection, product.id(), "SALE_OUT", -quantity, stock, orderNo,
                "销售出库", time);
    }

    private void insertMovement(Connection connection, long productId, String type, int quantity,
                                int balanceAfter, String referenceNo, String remark,
                                LocalDateTime time) throws SQLException {
        execute(connection,
                "INSERT INTO stock_movement (product_id, type, quantity, balance_after, reference_no, " +
                        "remark, created_at) VALUES (?,?,?,?,?,?,?)",
                productId, type, quantity, balanceAfter, referenceNo, remark, Timestamp.valueOf(time));
    }

    private void insertLog(Connection connection, StoreRow store, EmployeeRow employee,
                           String module, String action, String detail,
                           LocalDateTime time) throws SQLException {
        execute(connection,
                "INSERT INTO operation_log (store_id, employee_id, employee_name, employee_no, " +
                        "operator_type, module, action, detail, created_at) VALUES (?,?,?,?,?,?,?,?,?)",
                store.id(), employee.id(), employee.name(), employee.username(), "USER",
                module, action, detail, Timestamp.valueOf(time));
    }

    private List<MemberRow> ensureMembers(Connection connection, StoreRow store, EmployeeRow employee,
                                          int productCount) throws SQLException {
        LocalDateTime createdAt = LocalDateTime.now().minusDays(30);
        String[] surnames = {
                SURNAMES[(int) (store.id() % SURNAMES.length)],
                SURNAMES[(int) ((store.id() + 3) % SURNAMES.length)]
        };
        List<MemberRow> members = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            String phone = "139" + store.id() + "00000" + (i + 1);
            if (count(connection, "SELECT COUNT(*) FROM member WHERE store_id = " + store.id()
                    + " AND phone = '" + phone + "'") == 0) {
                execute(connection,
                        "INSERT INTO member (store_id, name, phone, balance, discount, member_type, " +
                                "registered_by_id, registered_by_name, registered_by_no, created_at) " +
                                "VALUES (?,?,?,?,?,?,?,?,?,?)",
                        store.id(), surnames[i] + "XX", phone, new BigDecimal("5000.00"),
                        i == 0 ? new BigDecimal("0.9500") : new BigDecimal("1.0000"), "STORE",
                        employee.id(), employee.name(), employee.username(), Timestamp.valueOf(createdAt));
            }
            members.add(new MemberRow(queryId(connection,
                    "SELECT id FROM member WHERE store_id = " + store.id() + " AND phone = '" + phone + "'"),
                    surnames[i] + "XX", phone, i == 0 ? new BigDecimal("0.9500") : BigDecimal.ONE));
        }

        if (store.id() == 1L) {
            String phone = "13900000099";
            if (count(connection, "SELECT COUNT(*) FROM member WHERE phone = '" + phone + "'") == 0) {
                execute(connection,
                        "INSERT INTO member (store_id, name, phone, balance, discount, member_type, " +
                                "registered_by_id, registered_by_name, registered_by_no, created_at) " +
                                "VALUES (?,?,?,?,?,?,?,?,?,?)",
                        1L, "周XX", phone, new BigDecimal("8000.00"), new BigDecimal("0.9000"),
                        "PREMIUM", employee.id(), employee.name(), employee.username(),
                        Timestamp.valueOf(createdAt));
            }
        }
        Long premiumId = queryIdOrNull(connection,
                "SELECT id FROM member WHERE phone = '13900000099' AND member_type = 'PREMIUM'");
        if (premiumId != null) {
            members.add(new MemberRow(premiumId, "周XX", "13900000099", new BigDecimal("0.9000")));
        }
        return members;
    }

    private List<StoreRow> loadStores(Connection connection) throws SQLException {
        List<StoreRow> stores = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT id, name FROM store ORDER BY id")) {
            while (resultSet.next()) {
                stores.add(new StoreRow(resultSet.getLong("id"), resultSet.getString("name")));
            }
        }
        return stores;
    }

    private List<ProductRow> loadProducts(Connection connection, long storeId) throws SQLException {
        List<ProductRow> products = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, sku, name, unit, sale_price, purchase_price FROM product " +
                        "WHERE store_id = ? AND status = 1 ORDER BY id")) {
            statement.setLong(1, storeId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    products.add(new ProductRow(
                            resultSet.getLong("id"),
                            resultSet.getString("sku"),
                            resultSet.getString("name"),
                            resultSet.getString("unit"),
                            resultSet.getBigDecimal("sale_price"),
                            resultSet.getBigDecimal("purchase_price")));
                }
            }
        }
        return products;
    }

    private EmployeeRow loadCashier(Connection connection, long storeId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, name, username FROM employee WHERE store_id = ? " +
                        "ORDER BY (job_title = '收银员') DESC, id LIMIT 1")) {
            statement.setLong(1, storeId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return new EmployeeRow(resultSet.getLong("id"), resultSet.getString("name"),
                            resultSet.getString("username"));
                }
            }
        }
        return null;
    }

    private List<ProductRow> pickProducts(List<ProductRow> products, int offset, int count) {
        List<ProductRow> picked = new ArrayList<>();
        for (int i = 0; i < count && i < products.size(); i++) {
            picked.add(products.get(Math.floorMod(offset + i * 2, products.size())));
        }
        return picked;
    }

    private long insertAndReturnId(Connection connection, String sql, Object... args) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, args);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("Failed to obtain generated id");
    }

    private void execute(Connection connection, String sql, Object... args) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, args);
            statement.executeUpdate();
        }
    }

    private void bind(PreparedStatement statement, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            statement.setObject(i + 1, args[i]);
        }
    }

    private int currentStock(Connection connection, long productId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT stock FROM product WHERE id = ?")) {
            statement.setLong(1, productId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }

    private long count(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        }
    }

    private Long queryId(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next()) {
                return resultSet.getLong(1);
            }
        }
        return null;
    }

    private Long queryIdOrNull(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getLong(1) : null;
        }
    }

    private record StoreRow(Long id, String name) {
    }

    private record EmployeeRow(Long id, String name, String username) {
    }

    private record ProductRow(Long id, String sku, String name, String unit,
                              BigDecimal salePrice, BigDecimal purchasePrice) {
    }

    private record MemberRow(Long id, String name, String phone, BigDecimal discount) {
    }
}
