# 本次项目整理报告

## 已完成

- 新建后端README，重写前端README，统一当前功能、启动、打包、测试及提交说明，移除未实现结算等旧描述。
- 保留原本机连接到被忽略的.local/dev.yml；测试连接移到.local/test.yml，JAR只包含外部导入入口和公开默认值。
- 新增四张基础表脚本000和完整初始化入口init.sql，脚本只有结构、没有现有用户和业务数据。
- 全部Spring Boot测试切换test配置，在新建独立库从零初始化，后台全库超时扫描关闭。
- 新增数据库初始化与重复执行验证；112项全量测试通过，前后端打包通过。
- 验证Git忽略规则，验证JAR不包含本机数据库密码及私有配置。
- 旧HTTP请求保留在requests.local.http，公开requests.http改用环境变量，补充无真实密码的环境示例。
- 删除PasswordDemo.java、HELP.md；删除前端无调用的直接下单请求和无效orderLoading。
- 现有Vue组件均有引用，基础CSS仍在使用，保留当前界面布局和配色。
- 统一Java资源/编译UTF-8，移除POM模板空段，将Wrapper版本对齐本机验证的Maven版本。
- 规范Vite配置，开发工具只在开发服务启用，前端工程名改为mini-mall-frontend并同步锁文件元数据。
- 模块文档中的绝对本机链接改为相对链接或前端工程路径说明。

## 文件清单

新增公开文件：

- README.md
- config/dev.example.yml、config/test.example.yml
- src/main/resources/application-local.yml
- src/test/resources/application-test.yml
- src/test/java/com/example/minimall/DatabaseInitializationTest.java
- sql/000_core_schema.sql、sql/init.sql
- http-client.env.example.json
- docs/database.md、docs/project-cleanup.md

修改后端：.gitignore、pom.xml、.mvn/wrapper/maven-wrapper.properties、requests.http、src/main/resources/application.yml；
UserService.java、AuthController.java中的练习残留注释；8个现有SpringBoot测试类加入test配置。
另将原有模块文档中的本机绝对链接与数据库初始化顺序整理为可移植形式。

修改前端：README.md、.gitignore、package.json、package-lock.json、vite.config.ts、src/App.vue、
src/api/orders.js、src/components/ProductDetailPanel.vue。

删除后端：HELP.md、src/test/java/com/example/minimall/PasswordDemo.java。

仅本机保留、不提交：.local目录（开发/测试连接和本次验证日志）、requests.local.http、http-client.private.env.json。
target、dist、node_modules和uploads保留在本机，并由忽略规则排除；没有删除现有业务数据或图片。
未初始化Git、未提交或推送GitHub，也未执行线上部署。

## 当前操作

已有本机连接可继续使用，重启后端即可读取.local/dev.yml。新环境按README初始化并填写示例配置。
后端JAR为target/mini-mall-0.0.1-SNAPSHOT.jar；前端为dist。部署仍需自己的服务环境与持久化图片目录。
