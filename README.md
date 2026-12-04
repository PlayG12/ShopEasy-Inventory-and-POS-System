# ShopEasy 进销存收银系统

面向中小型门店的进销存 + 收银管理系统（Web 版）。覆盖商品、会员、采购入库、收银结算、库存流水、门店账单、操作日志和经营报表，按门店隔离数据，按角色控制权限。

- 前端：Vue 3 + TypeScript + Vite + Element Plus
- 后端：Spring Boot 3.3 + Java 21 + MyBatis-Plus
- 数据库：MySQL 8 + Flyway 自动迁移

> 本文档按「从 GitHub 拉取代码、从零开始运行」的顺序编写，照着做即可在本地跑起来。

---

## 1. 功能概览

| 模块 | 主要能力 |
| --- | --- |
| 登录鉴权 | 工号 + 密码登录；登录页支持工号 + 原密码自助修改密码；使用初始密码 123456 登录后强制修改（6-10 位字母与数字） |
| 经营概览 | 今日销售额、订单数、客单价、本月销售额、库存预警；近 7 天趋势与商品排行，每 30 秒自动刷新 |
| 收银台 | 分类筛选、商品搜索、购物车；会员余额 / 现金 / 混合支付；普通现金结算与找零 |
| 门店账单 | 支付成功自动生成只读账单，可查看商品明细、金额、支付方式、收银员 |
| 商品管理 | 商品增删改查、分类管理、库存预警、按门店隔离 |
| 采购入库 | 创建采购单即入库，支持 PDF 附件上传，自动增加库存并生成流水 |
| 库存流水 | 出入库流水查询、变动后库存；当前库存列表与预警状态 |
| 会员管理 | 门店会员 / 高级会员（全公司门店通用）、余额与折扣、登记人快照 |
| 门店管理 | 本店店员、本店商品、本店账单、本店日志（账单与日志只读） |
| 员工管理 | 管理员新增员工（工号按「年月 + 4 位序号」自动生成）、编辑姓名、手机号、职务、门店；状态支持在职 / 请假 / 出差 / 离职 |
| 用户与角色 | 超级管理员、系统管理员、门店经理、店员四类角色；新增用户无需设置密码，默认 123456，首次登录强制修改 |
| 经营报表 | 销售汇总、趋势、商品销量与毛利排行、收银员对账、门店经营汇总 |
| 操作日志 | 登录、收银、采购、会员、商品等操作自动留痕；仅老板可删除日志 |

支付与采购会联动库存：销售扣减库存并写入 `SALE_OUT` 流水，采购增加库存并写入 `PURCHASE_IN` 流水；两种操作都会写入门店操作日志。

---

## 2. 环境要求

| 软件 | 版本要求 | 说明 |
| --- | --- | --- |
| JDK | 21 | 项目按 Java 21 编译，低于 21 会报 `release version 21 not supported` |
| Maven | 3.8+ | 用于编译和启动后端 |
| Node.js | 20.19+ 或 22.12+ | 满足 Vite 8 要求 |
| MySQL | 8.x | 本地安装即可，项目不使用 Docker |

不需要 Docker。Windows、macOS、Linux 均可运行，本文命令以 Windows PowerShell 为例。

---

## 3. 从零开始：拉取代码并运行

### 3.1 克隆仓库

```powershell
git clone https://github.com/PlayG12/ShopEasy-Inventory-and-POS-System.git
cd ShopEasy-Inventory-and-POS-System
```

### 3.2 创建数据库

使用有建库权限的 MySQL 账号（如 `root`）执行：

```sql
CREATE DATABASE IF NOT EXISTS shopeasy
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'shopeasy'@'localhost' IDENTIFIED BY '请替换为你的数据库密码';
GRANT ALL PRIVILEGES ON shopeasy.* TO 'shopeasy'@'localhost';
FLUSH PRIVILEGES;
```

表结构和演示数据由 Flyway 在后端首次启动时自动创建，**不需要手工导入任何 SQL**。

### 3.3 创建本地配置文件

仓库不会提交数据库密码。请在 `server/config/` 下新建 `application-local.yml`：

```yaml
spring:
  datasource:
    username: ${DB_USER:shopeasy}
    password: ${DB_PASSWORD:请替换为你的数据库密码}
```

要点：

- 后端默认激活 `local` profile，会自动读取该文件；
- `server/config/application-local.yml` 已被 `.gitignore` 忽略，不会被提交；
- 也可以不创建该文件，改用环境变量 `DB_USER`、`DB_PASSWORD`。

### 3.4 启动后端

```powershell
cd server
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"   # 按本机 JDK 21 实际路径调整
mvn spring-boot:run
```

也可以在项目根目录运行启动脚本（自动查找 JDK 21）：

```powershell
.\run-server.ps1
```

看到 `Started ShopEasyApplication` 即启动成功。首次启动会自动：

1. 执行 Flyway 迁移，创建全部表结构（V1 ~ V27）；
2. 写入四家武汉门店、员工账号、商品分类与演示商品等初始数据；
3. 生成最近 30 天的采购、销售、会员与操作日志演示数据，登录后即可在经营概览、报表和流水中看到数据，无需手工造数。

后端默认端口 `8080`。

### 3.5 启动前端

另开一个终端：

```powershell
cd web
npm install      # 首次运行需要，之后可跳过
npm run dev
```

浏览器访问 <http://localhost:5173>。开发环境已把 `/api` 代理到 `http://localhost:8080`。

### 3.6 登录系统

使用超级管理员账号登录：

| 账号 | 密码 |
| --- | --- |
| `2026120001` | `123456` |

更多演示账号见下方「初始账号」。

### 3.7 启动验证

| 检查项 | 地址 / 操作 |
| --- | --- |
| 后端健康检查 | <http://localhost:8080/api/health> |
| 接口文档（Swagger UI） | <http://localhost:8080/swagger-ui.html> |
| 前端页面 | <http://localhost:5173> |
| 登录接口 | `POST /api/auth/login`，请求体 `{"username":"2026120001","password":"123456"}` |

除健康检查、登录和接口文档外，其余接口都需要在请求头携带 `Authorization: Bearer <token>`。

---

## 4. 初始账号

首次启动时 Flyway 会创建以下演示账号，初始密码均为 `123456`。登录账号即工号，规则为「入职年月 + 4 位序号」。

| 角色 | 所属门店 | 姓名 | 工号 | 职务 |
| --- | --- | --- | --- | --- |
| 超级管理员（老板，唯一） | 总部 | 李XX | 2026120001 | 老板 |
| 门店经理 | 江汉食品店 | 张XX | 2026120003 | 店长 |
| 店员 | 江汉食品店 | 王XX | 2026120004 | 收银员 |
| 店员 | 江汉食品店 | 周XX | 2026120005 | 理货员 |
| 门店经理 | 武昌五金杂货店 | 刘XX | 2026120006 | 店长 |
| 店员 | 武昌五金杂货店 | 陈XX | 2026120007 | 收银员 |
| 店员 | 武昌五金杂货店 | 赵XX | 2026120008 | 理货员 |
| 系统管理员 | 总部 | 郑XX | 2026120010 | 技术主管 |
| 门店经理 | 洪山食品店 | 黄XX | 2026120011 | 店长 |
| 店员 | 洪山食品店 | 林XX | 2026120012 | 收银员 |
| 店员 | 洪山食品店 | 何XX | 2026120013 | 理货员 |
| 门店经理 | 汉阳五金杂货店 | 高XX | 2026120014 | 店长 |
| 店员 | 汉阳五金杂货店 | 罗XX | 2026120015 | 收银员 |
| 店员 | 汉阳五金杂货店 | 梁XX | 2026120016 | 理货员 |

说明：

- 密码使用 BCrypt 加密存储；以上密码仅用于本地演示，正式使用前请修改。
- 首次使用 `123456` 登录后，系统会强制进入「修改初始密码」页面，新密码需为 6-10 位字母与数字组合；修改完成后用新密码登录。
- 登录页右下角提供「修改密码」，可凭工号 + 原密码自助修改，无需先登录。
- 新增员工、新增用户的初始密码均为 `123456`，首次登录须修改。
- 超级管理员全系统唯一，不可删除或停用；超级管理员与系统管理员不归属具体门店。
- 管理员账号看不到「收银台」菜单；门店经理与店员只能查看本店数据。

---

## 5. 权限与数据隔离

| 角色 | 可见范围 |
| --- | --- |
| 超级管理员（老板） | 全部门店与全部功能；可删除操作日志 |
| 系统管理员 | 全部门店与大部分管理功能；不可删除日志 |
| 门店经理 | 本店收银台、商品、采购、库存、会员、报表、门店管理（店员 / 商品 / 账单 / 日志） |
| 店员 | 本店收银台、商品、采购、库存、会员、报表等日常操作 |

隔离规则：

- 门店经理与店员只能查看本店数据，后端会强制校验，不能通过修改请求参数越权；
- 管理员可在页面选择「全部门店（汇总）」或指定门店；
- 高级会员由登记门店管理，其他门店可以查看并在收银台使用，但不能编辑或删除；
- 门店账单与操作日志不提供修改、删除入口（日志仅老板可删除）。

---

## 6. 关键配置

基础配置位于 `server/src/main/resources/application.yml`，本地数据库账号在 `server/config/application-local.yml` 覆盖。

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `DB_HOST` | `localhost` | MySQL 地址 |
| `DB_PORT` | `3306` | MySQL 端口 |
| `DB_NAME` | `shopeasy` | 数据库名 |
| `DB_USER` | `root` | 数据库用户名 |
| `DB_PASSWORD` | 空 | 数据库密码 |
| `SERVER_PORT` | `8080` | 后端端口 |
| `UPLOAD_DIR` | `uploads` | 附件存储根目录，相对后端启动目录 |
| `JWT_SECRET` | 开发默认值 | JWT 签名密钥，生产环境必须覆盖 |
| `JWT_EXPIRE_HOURS` | `12` | 登录令牌有效期（小时） |

其他约定：

- 采购单 PDF 仅允许 `.pdf`，单文件最大 `10MB`；
- PDF 默认保存在 `server/uploads/purchases/{storeId}/`，该目录已被 `.gitignore` 忽略；
- 修改后端端口后，需要同步修改前端代理 `web/vite.config.ts` 中的目标地址。

---

## 7. 构建与部署

### 7.1 后端打包

```powershell
cd server
mvn -DskipTests package
java -jar target/shopeasy-server-0.1.0.jar
```

生产环境建议通过环境变量提供数据库密码和 `JWT_SECRET`，并确保附件目录 `UPLOAD_DIR` 可写。

### 7.2 前端打包

```powershell
cd web
npm run build
```

产物输出到 `web/dist`。可部署到 Nginx 等静态服务器，并把 `/api` 反向代理到后端 `8080` 端口。示例：

```nginx
server {
    listen 80;
    server_name example.com;

    root /path/to/web/dist;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8080/api/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

---

## 8. 数据库迁移

- 所有表结构与初始数据由 Flyway 管理，脚本位于 `server/src/main/resources/db/migration/`；
- 当前迁移版本为 `V1` ~ `V27`，后端启动时自动按顺序执行；
- **已经执行过的迁移文件不要修改**；需要变更表结构时新增迁移文件（如 `V25__xxx.sql`）；
- 如果某次迁移失败，数据库会留下失败记录，后端将无法继续启动。可执行官方修复命令后重启：

```powershell
$env:DB_HOST_LOCAL = "127.0.0.1"
$env:DB_PORT_LOCAL = "3306"
$env:DB_NAME_LOCAL = "shopeasy"
$env:DB_USER_LOCAL = "shopeasy"
$env:DB_PASSWORD_LOCAL = "你的数据库密码"

cd server
mvn flyway:repair
```

修复只会移除失败的迁移记录，不会改动业务数据。

---

## 9. 目录结构

```text
ShopEasy Inventory and POS System/
├── server/                              # 后端 Spring Boot
│   ├── config/
│   │   └── application-local.yml        # 本地数据库配置（不提交）
│   ├── src/main/java/com/shopeasy/
│   │   ├── common/                      # 统一响应、分页、异常处理
│   │   ├── config/                      # Web、安全、MyBatis 配置
│   │   ├── module/                      # auth / user / store / product / member
│   │   │                                # pos / purchase / inventory / report / log
│   │   └── security/                    # JWT 与登录用户上下文
│   └── src/main/resources/
│       ├── application.yml
│       └── db/migration/                # Flyway 迁移脚本 V1 ~ V27
├── web/                                 # 前端 Vue 3 + Vite
│   └── src/
│       ├── api/                         # Axios 封装与接口定义
│       ├── layout/                      # 主框架布局与菜单
│       ├── router/                      # 路由与角色守卫
│       ├── stores/                      # Pinia：登录态、购物车
│       ├── styles/                      # 全局样式
│       └── views/                       # 页面
├── run-server.ps1                       # 可选：一键启动后端
└── README.md
```

---

## 10. 常见问题

**报错 `release version 21 not supported`**

当前 JDK 低于 21。安装 JDK 21，设置 `JAVA_HOME` 后重新打开终端。

**8080 端口被占用**

```powershell
netstat -ano | findstr :8080
```

关闭占用进程，或使用其他端口：

```powershell
$env:SERVER_PORT = "8081"
```

同时修改 `web/vite.config.ts` 中的代理地址。

**数据库连接失败**

确认 MySQL 已启动、`shopeasy` 数据库已创建、`DB_USER` / `DB_PASSWORD` 正确，并且用户对 `shopeasy.*` 有权限。

**前端依赖安装或启动失败**

确认 Node.js 版本满足 `20.19+` 或 `22.12+`，删除 `web/node_modules` 后重新执行 `npm install`。

**PDF 上传失败**

只支持 `.pdf` 文件，单文件不超过 10MB；确认后端启动目录下 `uploads` 可写，或通过 `UPLOAD_DIR` 指定可写目录。

**PowerShell 控制台中文乱码**

数据库和接口均使用 UTF-8 / utf8mb4。如果只是 PowerShell 5 控制台显示乱码，属于终端编码问题，不影响浏览器中的实际数据。

**Flyway 迁移失败导致无法启动**

按第 8 节执行 `mvn flyway:repair` 后重启。不要手工修改已执行过的迁移文件。

---

## 11. 设计约定

- 库存以 `stock_movement` 流水为准，`product.stock` 为当前库存快照；
- 销售支付与采购入库在同一事务内更新库存并写入流水，避免账单与库存不一致；
- 账单、日志一经生成不可在页面修改；采购单保存商品名称、编码、单价等快照，商品后续改价不影响历史单据；
- 会员分「门店会员」与「高级会员」：前者仅登记门店可用，后者在公司旗下所有门店通用；
- 商品、店员、会员、采购单、账单、流水、日志均按 `store_id` 隔离；
- 暂不接入扫码枪、小票机等外接硬件，扫码按键盘输入处理，小票使用浏览器打印。
