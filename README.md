# 智能就医调度系统原型

项目包含三部分：

- 后端：Spring Boot，端口 `8080`
- Web 端：医生工作台、管理后台、患者联调页
- 鸿蒙端：HarmonyOS 患者端工程，目录 [medsched-deveco-run](/E:/TJsoft/bishe/medsched-deveco-run)

## 最常用启动方式

### 1. 演示模式：H2 内存库

适合快速演示，不依赖 MySQL。

在 [E:/TJsoft/bishe](/E:/TJsoft/bishe) 打开 PowerShell，执行：

```powershell
.\start-dev-bg.ps1
```

停止后端：

```powershell
.\stop-dev.ps1
```

特点：

- 一定能启动
- 账号和演示数据会自动初始化
- 新注册用户只会写入当前运行内存
- 重启后数据会重置

### 2. 持久化模式：MySQL

适合让注册数据直接出现在 MySQL / Workbench 里。

在 [E:/TJsoft/bishe](/E:/TJsoft/bishe) 打开 PowerShell，执行：

```powershell
$env:MYSQL_USER='root'
$env:MYSQL_PASSWORD='12345678'
$env:MYSQL_DB='medsched'
.\start-dev-bg.ps1 -Profile mysql
```

当前这台电脑上我已经验证通过：

- MySQL 服务：`MySQL80`
- 账号：`root`
- 密码：`12345678`
- 数据库：`medsched`

MySQL 模式特点：

- Web 和鸿蒙端都会写入 `medsched` 库
- 新注册用户会出现在 `patients` 和 `user_accounts` 表
- 重启后数据不会丢

## 启动成功后怎么确认

浏览器打开：

- [http://localhost:8080/](http://localhost:8080/)

如果能打开，就说明后端和 Web 静态页面都已经起来了。

日志文件：

- [spring-boot.out.log](/E:/TJsoft/bishe/spring-boot.out.log)
- [spring-boot.err.log](/E:/TJsoft/bishe/spring-boot.err.log)

## Web 端入口

- 首页：[http://localhost:8080/](http://localhost:8080/)
- 医生登录页：[http://localhost:8080/doctor-login.html](http://localhost:8080/doctor-login.html)
- 管理后台登录页：[http://localhost:8080/admin-login.html](http://localhost:8080/admin-login.html)
- 患者联调页：[http://localhost:8080/patient.html](http://localhost:8080/patient.html)

## 默认演示账号

管理员：

- `admin / 123`

医生：

- `doctor1 / 123`
- `doctor2 / 123`

患者：

- `patient1 / 123`
- `patient2 / 123`

## 鸿蒙端启动

用 DevEco Studio 打开：

- [E:/TJsoft/bishe/medsched-deveco-run](/E:/TJsoft/bishe/medsched-deveco-run)

当前鸿蒙端默认后端地址：

- `http://172.20.10.6:8080`

相关代码：

- [ApiClient.ets](/E:/TJsoft/bishe/medsched-deveco-run/entry/src/main/ets/common/ApiClient.ets)
- [Patient.ets](/E:/TJsoft/bishe/medsched-deveco-run/entry/src/main/ets/pages/Patient.ets)

## Web 和鸿蒙端如何连到同一套数据

### 用 H2 模式

- Web 和鸿蒙端都会连到同一个正在运行的 Spring Boot 进程
- 只要都指向同一个 `8080` 地址，数据就是同一套
- 但重启后数据会清空

### 用 MySQL 模式

- Web 和鸿蒙端都会写入 MySQL 的 `medsched` 库
- 注册用户、挂号、候诊、检查、回诊都会持久化
- 这是最适合联调和展示数据库数据的方式

## 真机联调

如果鸿蒙端跑在真机上：

1. 手机和电脑连同一个 Wi-Fi
2. 后端已经启动
3. 鸿蒙端后端地址填电脑局域网地址，例如 `http://172.20.10.6:8080`
4. 再登录或刷新业务数据

如果不知道电脑当前局域网 IP，可执行：

```powershell
Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '169.254*' -and $_.IPAddress -ne '127.0.0.1' } | Select-Object InterfaceAlias,IPAddress
```

## 防火墙

如果真机连不上，大概率是 Windows 防火墙没放行 `8080`。

管理员 PowerShell 执行：

```powershell
New-NetFirewallRule -DisplayName "MedSched Backend 8080" -Direction Inbound -Action Allow -Protocol TCP -LocalPort 8080 -Profile Public,Private,Domain
```

## 如果要看当前注册数据

### H2 模式

打开：

- [http://localhost:8080/h2-console](http://localhost:8080/h2-console)

连接参数：

- JDBC URL: `jdbc:h2:mem:medsched`
- User: `sa`
- Password: 留空

### MySQL 模式

在 MySQL Workbench 或命令行查看数据库：

- 数据库：`medsched`
- 表：`patients`
- 表：`user_accounts`

## 最短联调路径

### 如果你想让注册数据进 MySQL

1. 在 [E:/TJsoft/bishe](/E:/TJsoft/bishe) 执行：

```powershell
$env:MYSQL_USER='root'
$env:MYSQL_PASSWORD='12345678'
$env:MYSQL_DB='medsched'
.\start-dev-bg.ps1 -Profile mysql
```

2. 浏览器打开 [http://localhost:8080/doctor-login.html](http://localhost:8080/doctor-login.html)，用 `doctor2 / 123` 登录
3. DevEco Studio 运行 [E:/TJsoft/bishe/medsched-deveco-run](/E:/TJsoft/bishe/medsched-deveco-run)
4. 鸿蒙端用 `patient2 / 123` 登录，或者注册新患者
5. 去 MySQL Workbench 刷新 `medsched.user_accounts` 和 `medsched.patients`

## 关键文件

- 后端启动脚本：[start-dev-bg.ps1](/E:/TJsoft/bishe/start-dev-bg.ps1)
- 后端停止脚本：[stop-dev.ps1](/E:/TJsoft/bishe/stop-dev.ps1)
- 默认配置：[application.properties](/E:/TJsoft/bishe/src/main/resources/application.properties)
- MySQL 配置：[application-mysql.properties](/E:/TJsoft/bishe/src/main/resources/application-mysql.properties)
- 演示数据初始化：[DataInitializer.java](/E:/TJsoft/bishe/src/main/java/com/harmony/medsched/config/DataInitializer.java)
- Web 公共连接层：[portal-auth.js](/E:/TJsoft/bishe/src/main/resources/static/portal-auth.js)
- 鸿蒙患者页：[Patient.ets](/E:/TJsoft/bishe/medsched-deveco-run/entry/src/main/ets/pages/Patient.ets)
- 鸿蒙 API 封装：[ApiClient.ets](/E:/TJsoft/bishe/medsched-deveco-run/entry/src/main/ets/common/ApiClient.ets)
