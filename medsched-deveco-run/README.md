# MedSched HarmonyOS 患者端

工程目录：

- [E:/TJsoft/bishe/medsched-deveco-run](/E:/TJsoft/bishe/medsched-deveco-run)

## 启动前先做什么

鸿蒙端依赖后端 `8080` 服务，先在 [E:/TJsoft/bishe](/E:/TJsoft/bishe) 启动后端。

### 快速演示：H2 模式

```powershell
cd E:\TJsoft\bishe
.\start-dev-bg.ps1
```

### 数据持久化：MySQL 模式

```powershell
cd E:\TJsoft\bishe
$env:MYSQL_USER='root'
$env:MYSQL_PASSWORD='12345678'
$env:MYSQL_DB='medsched'
.\start-dev-bg.ps1 -Profile mysql
```

说明：

- H2 模式适合快速跑通，数据重启后会清空
- MySQL 模式会把注册、挂号等数据写入 `medsched` 库

## 如何运行鸿蒙端

1. 用 DevEco Studio 打开工程 [E:/TJsoft/bishe/medsched-deveco-run](/E:/TJsoft/bishe/medsched-deveco-run)
2. 运行应用到模拟器或真机

当前 HAP 输出：

- [entry-default-unsigned.hap](/E:/TJsoft/bishe/medsched-deveco-run/entry/build/default/outputs/default/entry-default-unsigned.hap)

## 当前默认后端地址

患者端默认后端：

- `http://172.20.10.6:8080`

相关代码：

- [ApiClient.ets](/E:/TJsoft/bishe/medsched-deveco-run/entry/src/main/ets/common/ApiClient.ets)
- [Patient.ets](/E:/TJsoft/bishe/medsched-deveco-run/entry/src/main/ets/pages/Patient.ets)

## 默认可用账号

患者：

- `patient1 / 123`
- `patient2 / 123`

医生：

- `doctor1 / 123`
- `doctor2 / 123`

管理员：

- `admin / 123`

## 注册用户为什么有时数据库里看不到

如果后端是 H2 模式：

- 注册成功后数据只在当前内存里
- 去 MySQL Workbench 看不到

如果你希望注册用户直接出现在数据库里：

- 请用 MySQL 模式启动后端
- 注册数据会进入 `medsched.patients` 和 `medsched.user_accounts`

## 定位说明

“读取定位”现在支持两种情况：

- 能拿到系统定位：直接填入真实定位
- 权限未授予或模拟器不给定位：自动切换为院区附近的演示定位

所以就算当前设备拿不到真实定位，也不会再把挂号流程卡死。

## 真机联调

1. 手机和电脑连同一个 Wi-Fi
2. 后端已经启动
3. 鸿蒙端指向电脑局域网地址，例如 `http://172.20.10.6:8080`

如果真机仍然访问不到，先放行防火墙：

```powershell
New-NetFirewallRule -DisplayName "MedSched Backend 8080" -Direction Inbound -Action Allow -Protocol TCP -LocalPort 8080 -Profile Public,Private,Domain
```

## 常用入口

- 后端首页：[http://localhost:8080/](http://localhost:8080/)
- 医生登录页：[http://localhost:8080/doctor-login.html](http://localhost:8080/doctor-login.html)
- 管理后台登录页：[http://localhost:8080/admin-login.html](http://localhost:8080/admin-login.html)
- H2 Console：[http://localhost:8080/h2-console](http://localhost:8080/h2-console)
