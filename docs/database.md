# 数据库初始化与独立测试库

## 空数据库初始化

使用MySQL 8.0.16以上。从后端项目根目录进入MySQL命令行客户端，执行source sql/init.sql;。
init.sql创建空mini_mall库，随后执行000_core_schema.sql及001至006模块脚本。
SOURCE属于MySQL客户端命令；Navicat等GUI请先创建并选中数据库，再依次执行000至006文件内容。

000补齐用户、分类、商品、订单四张基础表；001至006补齐地址、购物车、明细、支付、退款、超时字段和索引。
全部脚本可重复执行且不删除数据，但不是完整的版本化迁移框架：已有同名表结构若与预期不符，应先核对并备份。
当前开发库保持原有连接和业务数据，不执行init.sql切换或重建它。

脚本只含结构，不含当前用户、密码、订单或商品数据；需要演示内容时由界面自行创建。

## 独立测试库

例如在MySQL中执行：

```sql
CREATE DATABASE mini_mall_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

复制config/test.example.yml到.local/test.yml，填写测试库地址及账号。数据库名以mini_mall_test开头，不能指向开发库。
src/test/resources/application-test.yml自动导入该私有文件，并在启动时初始化全部表；测试类显式激活test配置。
本机整理时已创建空的独立测试库并填好私有连接，不需要重新复制覆盖。

也可以不创建私有文件，改用TEST_DB_URL、TEST_DB_USERNAME、TEST_DB_PASSWORD环境变量。
若已存在.local/test.yml，其配置优先；如需环境变量直接覆盖，使用SPRING_DATASOURCE_URL、
SPRING_DATASOURCE_USERNAME、SPRING_DATASOURCE_PASSWORD这些标准Spring变量。

运行mvn test执行全部测试；mvn clean verify还会打包。测试禁用后台全库超时扫描，并清理自己的临时数据。
DatabaseInitializationTest检查独立库、完整表结构，以及重复初始化仍保留已有记录。
本次验证从新建空测试库开始完成112项测试，打包阶段首次补齐缺少的插件依赖后已成功。

## 本机配置与备份

.local/dev.yml保留原开发库连接，.local/test.yml只连接独立测试库，均由.gitignore忽略，且位于JAR资源目录之外。
不要把.local、http-client.private.env.json、requests.local.http、数据库数据导出或uploads推送到GitHub。
生产部署备份数据库和图片目录；恢复时同时保留对应image_url与实际文件。
