# Changelog

卫生信息系统自动助手（AutoHelper）的版本变更记录。

格式基于 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

## [Unreleased]

### Added

- 迁移WPF版新建健康体检表功能
- 修改转诊医院逻辑
- 迁移导入签约服务功能

### Changed

- 运行日志改写到 `~/.healthsystemautohelper/yyyy-MM-dd.log`，按天滚动并保留最近 30 天；日志实现替换为 SLF4J + Logback，设置页同步显示并打开新目录
- 升级构建工具链与依赖：Kotlin 2.4.21、Compose Multiplatform 1.12.2（Material3 1.12.0-alpha03）、compose-hot-reload 1.3.0-beta02、Selenium 4.51.0、Apache POI 5.5.1、coroutines 1.11.0、lifecycle 2.11.0、navigation 2.10.0-rc01、filekit 0.16.0、kotlinx-changelog 2.5.0
- Compose 依赖改用版本目录显式坐标（`libs.compose.*`），桌面运行时改用 `desktop-jvm-windows-x64`，并移除已废弃的 `compose.*` 访问器
- Kotlin 2.4 起 context parameters 稳定，移除 `-Xcontext-parameters` 编译参数
- 签约服务导入改为新入口（家医签约 › 签约服务记录 › 签约(F1)）与新签约名单（16 列），按系统人群分类勾选家庭包，系统默认地址同步更新

### Deprecated

### Removed

### Fixed

- 单条记录导入失败、任务级异常等运行时错误现在会写入日志文件并保留堆栈，不再只显示在界面

### Security

## [1.7.0] - 2026-03-28

### Added

- 完善体检表增加老年人认知功能选项选择
- 完善体检表增加老年人情感状态选项选择

## [1.6.0] - 2026-03-08

### Added

- 从WPF版迁移完善体检表功能

## [1.5.0] - 2026-02-25

### Changed

- 调整下次随访日期输入逻辑

## [1.4.1] - 2026-02-24

### Fixed

- 修复糖尿病分组评估导入时日期未输入问题

## [1.4.0] - 2026-02-22

### Added

- 增加糖尿病分组评估导入功能

## [1.3.0] - 2026-02-19

### Added

- 增加高血压分组评估导入功能

## [1.0.8] - 2025-09-27

### Fixed

- 修复糖尿病随访转诊内容连续导入异常，问题与随访性质相同
- 修复高血压随访转诊内容连续导入异常，问题与随访性质相同

## [1.0.7] - 2025-09-27

### Changed

- 糖尿病随访增加部分默认导入字段

### Fixed

- 修复糖尿病随访随访性质无法点击bug
- 修复糖尿病随访转诊内容无法导入bug

## [1.0.6] - 2025-09-24

### Fixed

- 修复高血压随访随访性质无法点击bug

## [1.0.3] - 2025-09-04

### Fixed

- 修复糖尿病随访点击确定保存时因为服药不同导致弹窗行为不同的导入异常

## [1.0.2] - 2025-09-04

### Fixed

- 修复高血压随访点击确定保存时可能无确定按钮导致的导入异常

## [1.0.1] - 2025-09-04

### Fixed

- 修复高血压随访点击计划日期数据时可能无确定按钮导致的导入异常

## [1.0.0] - 2025-09-04

### Added

- 新增高血压随访导入功能
- 新增糖尿病随访导入功能
