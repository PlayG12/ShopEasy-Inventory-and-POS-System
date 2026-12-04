-- 为新增门店配置商品
SET @store_hongshan = (SELECT id FROM store WHERE code = 'STORE-003');
SET @store_hanyang = (SELECT id FROM store WHERE code = 'STORE-004');
SET @category_daily = (SELECT id FROM category WHERE name = '日用品');

-- 洪山食品店：沿用江汉食品店的标准商品配置
INSERT INTO product (store_id, sku, barcode, name, category_id, unit, purchase_price, sale_price, stock, warning_stock, status, remark)
SELECT @store_hongshan, sku, barcode, name, category_id, unit, purchase_price, sale_price, stock, warning_stock, status, remark
FROM product
WHERE store_id = (SELECT id FROM store WHERE code = 'STORE-001');

-- 汉阳五金杂货店：五金工具、电工材料、劳保及日用商品
INSERT INTO product (store_id, sku, barcode, name, category_id, unit, purchase_price, sale_price, stock, warning_stock, status) VALUES
    (@store_hanyang, 'HW-0001', '6900000000031', '羊角锤 0.5kg', @category_daily, '把', 12.00, 18.00, 30, 5, 1),
    (@store_hanyang, 'HW-0002', '6900000000032', '螺丝刀套装', @category_daily, '套', 15.00, 25.00, 25, 5, 1),
    (@store_hanyang, 'HW-0003', '6900000000033', '活动扳手 8 寸', @category_daily, '把', 14.00, 22.00, 20, 5, 1),
    (@store_hanyang, 'HW-0004', '6900000000034', '电工胶带', @category_daily, '卷', 1.50, 3.00, 100, 20, 1),
    (@store_hanyang, 'HW-0005', '6900000000035', '五孔插座', @category_daily, '个', 6.00, 12.00, 40, 10, 1),
    (@store_hanyang, 'HW-0006', '6900000000036', 'LED 灯泡 9W', @category_daily, '个', 5.00, 10.00, 50, 10, 1),
    (@store_hanyang, 'HW-0007', '6900000000037', '棉纱手套', @category_daily, '双', 1.50, 3.50, 80, 20, 1),
    (@store_hanyang, 'HW-0008', '6900000000038', '安全帽', @category_daily, '顶', 15.00, 28.00, 20, 5, 1),
    (@store_hanyang, 'HW-0009', '6900000000039', '塑料收纳箱 50L', @category_daily, '个', 35.00, 59.00, 10, 3, 1),
    (@store_hanyang, 'HW-0010', '6900000000040', '垃圾袋 50 只', @category_daily, '卷', 3.00, 6.00, 60, 15, 1);
