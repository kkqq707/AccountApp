# 个人记账APP

> 一款基于 Kotlin 开发的 Android 个人财务管理应用，支持收支记录、分类管理、预算设置、账单日历、数据导出备份等功能，适合作为 Android 课程设计项目。

---

## 目录

- [项目简介](#项目简介)
- [项目功能](#项目功能)
- [技术栈](#技术栈)
- [项目结构说明](#项目结构说明)
- [页面模块说明](#页面模块说明)
- [数据库设计说明](#数据库设计说明)
- [核心功能流程](#核心功能流程)
- [运行环境](#运行环境)
- [运行步骤](#运行步骤)
- [项目亮点](#项目亮点)
- [已实现功能](#已实现功能)
- [后续优化方向](#后续优化方向)

---

## 项目简介

个人记账APP 是一款面向个人用户的日常财务管理工具。用户可以便捷地记录每一笔收入与支出，通过分类标签对账单进行归类管理，设置月度预算进行消费控制，并通过日历视图和统计图表直观地了解自己的财务情况。应用支持数据的 CSV 导出和数据库备份恢复，保障用户数据安全。

应用采用 Material Design 3 设计风格，界面简洁美观，交互流畅，具有较好的用户体验。

---

## 项目功能

### 核心功能模块

| 模块 | 说明 |
|------|------|
| **收支记录** | 支持收入与支出两种类型的账单记录，包含金额、分类、日期、备注、图片凭证信息 |
| **分类管理** | 内置 17 个默认分类（9 个支出 + 8 个收入），支持用户自定义添加、编辑、删除分类，每个分类配有 Emoji 图标 |
| **账单列表** | 支持按日期范围、收支类型、分类、月份进行组合筛选，并支持关键字模糊搜索 |
| **账单详情** | 查看单条账单的完整信息，支持编辑与删除操作 |
| **账单统计** | 按分类展示当月收支占比，通过进度条直观呈现各分类金额排行 |
| **预算管理** | 支持按月设置消费预算上限，实时显示预算使用进度与剩余额度，超预算时予以醒目提醒 |
| **账单日历** | 以月视图日历展示每日收支汇总，点击日期可查看当日账单明细 |
| **数据导出** | 支持将账单数据导出为 CSV 文件（通过系统文件选择器保存至指定目录）|
| **数据备份与恢复** | 支持将 SQLite 数据库文件完整备份至外部存储，以及从备份文件恢复数据 |
| **数据清理** | 提供"清除全部数据"功能（含二次确认），支持重置应用至初始状态 |
| **个人中心** | 展示月度收支汇总、历史累计统计、记账习惯分析（记账天数、最大支出、最常用分类）等 |

---

## 技术栈

| 技术 | 说明 |
|------|------|
| **开发语言** | Kotlin 1.9.20 |
| **最低 SDK** | Android 7.0（API 24） |
| **目标 SDK** | Android 14（API 34） |
| **编译 SDK** | API 34 |
| **构建工具** | Android Gradle Plugin 7.4.2 |
| **UI 框架** | Material Design 3（`com.google.android.material:material:1.11.0`） |
| **列表组件** | RecyclerView（`androidx.recyclerview:recyclerview:1.3.2`） |
| **布局方式** | ConstraintLayout（`androidx.constraintlayout:constraintlayout:2.1.4`） |
| **数据库** | SQLite（通过 `SQLiteOpenHelper` 原生操作，非 Room） |
| **本地存储** | SharedPreferences（用于保存月度预算数据） |
| **图片选择** | Storage Access Framework（`ACTION_OPEN_DOCUMENT`，无需额外权限） |
| **文件导出** | Storage Access Framework（`ACTION_CREATE_DOCUMENT`，无需额外权限） |

### 架构说明

项目采用传统的**多 Activity 架构**，不使用 Fragment、ViewModel 或依赖注入框架。每个页面对应一个独立的 Activity，每个 Activity 直接持有 `DatabaseHelper` 和 `BillDao` 实例进行数据库操作。页面间通过 `Intent` 显式跳转，底部导航栏通过 `include` 布局复用。

---

## 项目结构说明

```
AccountApp/
├── build.gradle                          # 项目级构建配置
├── settings.gradle                       # 模块与仓库配置
├── gradle.properties                     # Gradle 属性配置
├── app/
│   ├── build.gradle                      # 应用级构建配置（依赖、SDK版本等）
│   ├── proguard-rules.pro                # 混淆规则
│   └── src/
│       └── main/
│           ├── AndroidManifest.xml        # 应用清单（Activity注册、主题等）
│           ├── java/com/example/accountapp/
│           │   ├── MainActivity.kt                # 首页（主 Activity）
│           │   ├── AddBillActivity.kt             # 添加/编辑账单页
│           │   ├── BillDetailActivity.kt          # 账单详情页
│           │   ├── BillListActivity.kt            # 账单列表页（支持筛选搜索）
│           │   ├── BudgetActivity.kt              # 预算管理页
│           │   ├── CalendarActivity.kt            # 账单日历页
│           │   ├── CategoryManageActivity.kt      # 分类管理页
│           │   ├── DataManageActivity.kt          # 数据管理页（导出/备份/恢复）
│           │   ├── MineActivity.kt                # 个人中心页
│           │   ├── StatisticsActivity.kt          # 统计页
│           │   ├── adapter/                       # RecyclerView 适配器
│           │   │   ├── BillAdapter.kt             #   账单列表适配器
│           │   │   ├── CalendarDayAdapter.kt      #   日历日期适配器
│           │   │   └── CategoryManageAdapter.kt   #   分类管理适配器
│           │   ├── db/                            # 数据库层
│           │   │   ├── DatabaseHelper.kt          #   SQLiteOpenHelper 数据库帮助类
│           │   │   └── BillDao.kt                 #   数据访问对象（DAO）
│           │   └── model/                         # 数据模型
│           │       ├── Bill.kt                    #   账单数据类
│           │       ├── CalendarDay.kt             #   日历日期数据类
│           │       ├── CategoryItem.kt            #   分类数据类
│           │       └── DailySummary.kt            #   日收支汇总数据类
│           └── res/
│               ├── layout/                        # 布局文件（17个）
│               │   ├── activity_main.xml          #   首页布局
│               │   ├── activity_add_bill.xml      #   添加账单布局
│               │   ├── activity_bill_list.xml     #   账单列表布局
│               │   ├── activity_bill_detail.xml   #   账单详情布局
│               │   ├── activity_budget.xml        #   预算管理布局
│               │   ├── activity_calendar.xml      #   日历布局
│               │   ├── activity_category_manage.xml # 分类管理布局
│               │   ├── activity_data_manage.xml   #   数据管理布局
│               │   ├── activity_mine.xml          #   个人中心布局
│               │   ├── activity_statistics.xml    #   统计页布局
│               │   ├── bottom_nav.xml             #   底部导航栏（include复用）
│               │   ├── dialog_add_bill.xml        #   添加账单弹窗布局
│               │   ├── dialog_bill_detail.xml     #   账单详情弹窗布局
│               │   ├── dialog_category_edit.xml   #   分类编辑弹窗布局
│               │   ├── item_bill.xml              #   账单列表项布局
│               │   ├── item_calendar_day.xml      #   日历日期项布局
│               │   └── item_category_manage.xml   #   分类管理项布局
│               ├── drawable/                      # 矢量图形资源（21个）
│               │   ├── bg_*.xml                   #   各类背景样式（卡片、标签、按钮等）
│               │   ├── ic_add.xml                 #   添加图标
│               │   └── ic_launcher_*.xml          #   启动器图标
│               ├── values/
│               │   ├── colors.xml                 # 颜色定义
│               │   ├── strings.xml                # 字符串资源（中文）
│               │   └── themes.xml                 # Material 3 主题
│               └── mipmap-anydpi-v26/
│                   └── ic_launcher.xml            # 自适应图标配置
```

---

## 页面模块说明

### 1. 首页（MainActivity）

应用的启动页和主入口，提供以下功能：

- **月度收支概览卡片**：展示当月总收入、总支出和结余金额，使用渐变粉色背景卡片
- **快捷操作入口**：四个圆形图标按钮 ——「记支出」「记收入」「统计」「预算」
- **预算提示卡片**：显示当月预算使用进度，用 Emoji 表情（😊/😟/😱）表示预算健康度
- **最近账单列表**：展示最近 3 条账单记录，点击可跳转至账单列表页查看全部
- **底部导航栏**：四个 Tab ——「首页」「账单」「统计」「我的」，中央突出显示 "+" 添加按钮（FAB 风格）

### 2. 添加账单（AddBillActivity）

记账核心页面，支持新建和编辑两种模式：

- **类型切换**：收入 / 支出 Chip 切换，选中状态使用粉色高亮
- **金额输入**：数字键盘区域，支持小数点，金额验证（不允许为空或格式错误）
- **分类选择**：根据当前收支类型动态加载对应分类 Chip 列表，带有 Emoji 图标
- **日期选择**：点击日期区域弹出 DatePickerDialog，默认当天
- **备注输入**：可选的文本备注
- **图片凭证**：通过 Storage Access Framework 选择相册图片作为消费凭证附件，选中后显示缩略图
- **编辑模式**：从详情页进入时自动填充所有字段，保存时执行更新操作

### 3. 账单列表（BillListActivity）

功能最丰富的列表页面：

- **搜索栏**：顶部搜索框，支持按备注/分类名关键字模糊搜索
- **四级筛选 Chip 组**：
  - 日期范围：全部 / 今天 / 本月
  - 收支类型：全部 / 支出 / 收入
  - 分类筛选：动态加载所有可用分类
  - 月份筛选：列出有账单记录的月份
- **筛选结果合计**：实时显示当前筛选条件下的收入/支出总额
- **账单卡片列表**：使用 `BillAdapter` + `RecyclerView`，每个卡片展示分类 Emoji、名称、日期、金额（收入绿色 `+` 前缀，支出红色 `-` 前缀）、备注预览、图片凭证标识
- **点击跳转详情**：点击任一条账单进入 BillDetailActivity
- **组合筛选逻辑**：日期范围、分类和类型筛选使用 SQL 的 AND 条件组合，搜索使用 LIKE 模糊匹配

### 4. 账单详情（BillDetailActivity）

单条账单的完整信息展示：

- **顶部操作栏**：编辑按钮（铅笔图标）、删除按钮（垃圾桶图标）
- **详情内容**：大号分类 Emoji、分类名称、金额（带颜色和 +/- 前缀）、收支类型标签、备注内容、日期时间、图片凭证（如果有则显示大图）
- **删除操作**：点击删除按钮弹出确认对话框，确认后从数据库删除并返回上一页
- **编辑跳转**：点击编辑按钮带着账单 ID 跳转到 AddBillActivity 的编辑模式

### 5. 统计（StatisticsActivity）

按分类进行收支统计分析：

- **概览卡片**：当月收入 / 支出 / 结余汇总
- **月份筛选**：可选择查看不同月份的统计数据
- **类型切换**：支出统计 / 收入统计 Tab 切换
- **分类排行**：按金额降序展示前 8 个分类，使用横向进度条直观呈现各分类占比
  - 进度条宽度 = 该分类金额 / 最大分类金额 × 100%
  - 每条显示分类 Emoji、名称、金额、占比
- **颜色区分**：每个分类使用对应的主题色（餐饮 🟠、交通 🔵、购物 🩷 等）

### 6. 预算管理（BudgetActivity）

月度消费预算的设置与监控：

- **预算状态指示**：根据使用比例显示不同 Emoji 表情
  - 😊 健康（使用 < 80%）
  - 😟 警告（使用 80% ~ 100%）
  - 😱 超支（使用 > 100%）
- **进度条**：线性进度条，颜色随使用比例变化（绿色 → 琥珀色 → 红色）
- **数据展示**：预算金额、已支出金额、剩余金额
- **预算设置弹窗**：通过 Dialog 输入月度预算金额，数据通过 `SharedPreferences` 持久化
- **自动同步**：首页的预算卡片读取相同的 `SharedPreferences` 数据

### 7. 账单日历（CalendarActivity）

以月视图日历形式展示账单：

- **月份导航**：左右箭头按钮切换上/下月，标题显示当前年月
- **日历网格**：7 列 GridLayoutManager（日一二三四五六），使用 `CalendarDayAdapter`
  - 每个日期格显示日期数字，下方显示当日收入（绿色 "+"）和支出（红色 "-"）小计
  - 金额超过 10000 时使用简写显示（如 "1.2w"）
  - 今日日期高亮（描边圆圈）
  - 选中日期高亮（粉色填充圆圈）
- **当日账单列表**：点击日期后，下方展示当天的账单明细列表
- **数据来源**：按日汇总 `bills` 表数据，分别计算每日收入与支出总额

### 8. 分类管理（CategoryManageActivity）

收支分类的增删改查管理：

- **类型切换**：支出分类 / 收入分类 Tab 切换
- **分类列表**：使用 `CategoryManageAdapter` + `RecyclerView` 展示
  - 每个条目显示 Emoji 图标、分类名称
  - 编辑按钮（✏️）和删除按钮（🗑️）
- **添加分类**：底部 "+" 按钮弹出编辑弹窗，输入 Emoji 和分类名称
- **编辑分类**：点击编辑按钮弹出预填充的编辑弹窗
- **删除保护**：
  - 默认分类（`isDefault=1`）不可删除
  - 「其他」分类不可删除（保证始终有兜底分类）
  - 删除前检查是否有同名分类存在，防止重复
- **数据验证**：分类名称不能为空，不可与已有分类重名

### 9. 数据管理（DataManageActivity）

数据导出、备份与恢复的集中管理：

- **数据概览**：总账单数、分类数、累计收入总额、累计支出总额
- **导出 CSV**：
  - 通过 SAF `ACTION_CREATE_DOCUMENT` 让用户选择保存位置
  - CSV 包含表头（序号、金额、分类、备注、日期、类型、图片路径）
  - 字段使用逗号分隔，含逗号的字段使用双引号包裹（`csvEscape()` 方法处理）
- **备份数据库**：
  - 将当前 `account.db` 文件完整复制到用户选择的目录
  - 通过 SAF 创建目标文件，使用 `FileInputStream` / `FileOutputStream` 逐块复制
- **恢复数据库**：
  - 用户选择之前备份的 `.db` 文件
  - 关闭当前数据库连接 → 删除当前数据库文件 → 复制备份文件到应用内部存储
  - 恢复完成后需重启应用以重新建立数据库连接
- **清除全部数据**：二次确认弹窗，第一层警告，第二层要求确认删除全部账单和分类数据

### 10. 个人中心（MineActivity）

个人信息与数据汇总展示：

- **应用信息卡片**：应用名称、版本号
- **当月统计**：月收入、月支出、月结余
- **历史累计**：累计收入、累计支出、累计结余、账单总数
- **记账习惯**：当月记账天数、当月最大单笔支出、当月最常用分类
- **功能入口列表**：
  - 分类管理 → CategoryManageActivity
  - 数据管理 → DataManageActivity
  - 账单日历 → CalendarActivity
  - 预算管理 → BudgetActivity
  - 关于 → 展示应用简介 Dialog
- **底部导航栏**：与首页相同的四 Tab 导航

---

## 数据库设计说明

### 数据库信息

- **数据库名称**：`account.db`
- **数据库版本**：4
- **操作方式**：通过 `SQLiteOpenHelper` 子类 `DatabaseHelper` 手动管理，配合 `BillDao` 封装 SQL 操作

### 版本迁移历史

| 版本 | 变更内容 |
|------|----------|
| v1 → v2 | `bills` 表新增 `image_uri` 字段（图片凭证） |
| v2 → v3 | `bills` 表新增 `type` 字段（收入/支出类型） |
| v3 → v4 | 新建 `categories` 表，预置 17 个默认分类 |

### 表结构

#### 1. `bills` 表（账单表）

| 字段名 | 类型 | 约束 | 说明 |
|--------|------|------|------|
| `id` | INTEGER | PRIMARY KEY AUTOINCREMENT | 账单唯一标识 |
| `amount` | REAL | NOT NULL | 金额（单位：元） |
| `category` | TEXT | NOT NULL | 分类名称 |
| `note` | TEXT | - | 备注信息 |
| `date` | TEXT | NOT NULL | 日期时间（格式：`yyyy-MM-dd HH:mm:ss`） |
| `image_uri` | TEXT | NULLABLE | 图片凭证的 Content URI |
| `type` | TEXT | NOT NULL，默认 `'expense'` | 账单类型（`income` 或 `expense`） |

#### 2. `categories` 表（分类表）

| 字段名 | 类型 | 约束 | 说明 |
|--------|------|------|------|
| `id` | INTEGER | PRIMARY KEY AUTOINCREMENT | 分类唯一标识 |
| `name` | TEXT | NOT NULL | 分类名称 |
| `emoji` | TEXT | NOT NULL | 分类图标（Emoji 字符） |
| `type` | TEXT | NOT NULL | 分类类型（`income` 或 `expense`） |
| `sortOrder` | INTEGER | NOT NULL | 排序权重 |
| `isDefault` | INTEGER | NOT NULL，默认 0 | 是否为默认分类（1=是，0=否） |
| `createdAt` | TEXT | NOT NULL | 创建时间 |

### 预置默认分类

#### 支出分类（9 个）

| Emoji | 名称 | Emoji | 名称 |
|-------|------|-------|------|
| 🍔 | 餐饮 | 🚗 | 交通 |
| 🛍️ | 购物 | 🎮 | 娱乐 |
| 💊 | 医疗 | 📚 | 学习 |
| 🏠 | 居住 | 🐾 | 宠物 |
| 📦 | 其他 | | |

#### 收入分类（8 个）

| Emoji | 名称 | Emoji | 名称 |
|-------|------|-------|------|
| 💰 | 工资 | 🎁 | 奖金 |
| 💼 | 兼职 | 📈 | 投资 |
| 🧧 | 红包 | 🧾 | 报销 |
| ↩️ | 退款 | 📦 | 其他 |

### DAO 方法概览

`BillDao` 类提供了约 30 个数据操作方法，主要分为以下几类：

- **账单 CRUD**：`insert()`, `deleteById()`, `queryById()`, `updateBill()`, `deleteAllBills()`
- **筛选查询**：`queryByFilters()`, `queryByDate()`, `searchBills()`
- **聚合统计**：`getTotalIncome()`, `getTotalExpense()`, `getTotalBalance()`, `getTotalBillCount()`
- **月度统计**：`getMonthlyIncome()`, `getMonthlyExpense()`, `getMonthlyBillCount()`, `getMaxExpenseByMonth()`, `getMostUsedCategoryByMonth()`
- **分类管理**：`insertCategory()`, `updateCategory()`, `deleteCategoryById()`, `getCategoriesByType()`, `getAllCategories()`, `isCategoryNameExists()`
- **日历数据**：`getBillsByDate()`, `getDailySummaryByMonth()`, `getTotalAmountByDateAndType()`
- **分类统计**：`getCategoryStatsByMonthAndType()`

所有查询方法均使用 Kotlin 的 `cursor.use {}` 扩展函数，确保 Cursor 资源被正确关闭。

---

## 核心功能流程

### 1. 添加账单流程

```
首页点击 "+" 按钮 → 选择"记支出"或"记收入"
    → AddBillActivity（新建模式）
        → 输入金额（数字键盘）
        → 选择收支类型（默认与入口一致）
        → 选择分类（从 categories 表动态加载对应类型的分类）
        → 选择日期（DatePickerDialog，默认当天）
        → 输入备注（可选）
        → 选择图片凭证（可选，SAF ACTION_OPEN_DOCUMENT）
        → 点击保存 → BillDao.insert() → 返回首页并刷新
```

### 2. 账单筛选搜索流程

```
进入账单列表页
    → 加载所有账单（默认全量展示）
    → 用户选择筛选组合：
        ├── 日期范围 Chip（全部/今天/本月）
        ├── 收支类型 Chip（全部/支出/收入）
        ├── 分类 Chip（动态加载）
        └── 月份 Chip
    → BillDao.queryByFilters() 执行组合 SQL 查询
    → 顶部合计卡片实时更新筛选结果金额
    → RecyclerView 展示筛选后的账单列表
    → 可选：在搜索框输入关键字 → BillDao.searchBills() LIKE 模糊匹配
```

### 3. 预算管理流程

```
MainActivity 读取 SharedPreferences 获取当月预算
    → 从 BillDao 获取当月总支出
    → 计算使用比例 → 显示预算进度卡片

BudgetActivity：
    → 显示详细预算状态（进度条、金额、表情指示）
    → 用户点击"设置预算"→ 弹窗输入金额
    → 保存到 SharedPreferences（key: "monthly_budget"）
    → 返回后自动刷新首页的预算卡片
```

### 4. 数据导出与备份流程

```
CSV 导出：
    构建 CSV 内容（表头 + 所有账单数据行）
    → SAF ACTION_CREATE_DOCUMENT 选择保存路径
    → 写入文件内容

数据库备份：
    SAF ACTION_CREATE_DOCUMENT 选择保存路径
    → 获取当前数据库文件路径（context.getDatabasePath("account.db")）
    → FileInputStream 读取 → FileOutputStream 写入到目标
    → 逐块复制（buffer: 8192 字节）

数据库恢复：
    SAF ACTION_OPEN_DOCUMENT 选择 .db 备份文件
    → 关闭 DatabaseHelper 连接
    → 删除当前 account.db
    → 复制备份文件到内部数据库目录
    → 提示重启应用
```

---

## 运行环境

### 开发环境要求

| 项目 | 版本/说明 |
|------|-----------|
| **操作系统** | Windows / macOS / Linux |
| **JDK** | JDK 17 |
| **Android Studio** | Hedgehog (2023.1.1) 或更高版本 |
| **Gradle** | 8.x（通过 Gradle Wrapper 自动下载） |
| **Kotlin** | 1.9.20 |
| **Android SDK** | API 34（Android 14） |

### 设备要求

| 项目 | 要求 |
|------|------|
| **最低系统版本** | Android 7.0（API 24） |
| **推荐系统版本** | Android 12.0+（API 31+） |
| **存储空间** | 约 20MB（含数据库数据） |
| **权限要求** | 无需申请任何运行时权限（使用 SAF 访问文件） |

---

## 运行步骤

### 1. 克隆或下载项目

将项目目录 `AccountApp` 放置到本地工作空间。

### 2. 配置 JDK

确保本地已安装 JDK 17，并在 `gradle.properties` 中配置正确的 JDK 路径：

```properties
org.gradle.java.home=C\:/Users/YourUser/jdks/jdk17
```

### 3. 使用 Android Studio 打开项目

1. 启动 Android Studio
2. 选择 **File → Open**，定位到项目根目录 `AccountApp/`
3. 等待 Gradle 同步完成（首次同步需要下载依赖，可能需要几分钟）

### 4. 配置 Android SDK

确保在 **SDK Manager** 中已安装：
- Android SDK Platform 34
- Android SDK Build-Tools 34.0.0

### 5. 运行应用

- **方式一（模拟器）**：创建或启动一个 API 24+ 的 Android 虚拟设备（AVD），点击 `Run 'app'` 按钮
- **方式二（真机）**：通过 USB 连接 Android 设备并开启 USB 调试模式，点击 `Run 'app'` 按钮

### 6. 构建 APK

```bash
# Debug 版本
./gradlew assembleDebug

# Release 版本（未签名）
./gradlew assembleRelease
```

生成的 APK 文件位于 `app/build/outputs/apk/` 目录下。

---

## 项目亮点

### 1. 纯 Kotlin 开发

项目全部使用 Kotlin 语言编写，充分利用 Kotlin 的现代语言特性：
- `data class` 定义数据模型（`Bill`、`CalendarDay`、`CategoryItem`、`DailySummary`）
- 扩展函数简化代码（如 `cursor.use {}` 自动关闭 Cursor）
- 空安全类型（`String?`）处理可选字段
- Lambda 表达式实现回调（如 `onItemClick: (Bill) -> Unit`）

### 2. 原生 SQLite 数据库操作

不使用 Room 等 ORM 框架，而是通过 `SQLiteOpenHelper` 子类手动管理数据库，完整展现了 Android 原生数据库操作的底层实现：
- 手动编写 SQL 建表语句与版本迁移脚本
- 手动管理 `SQLiteDatabase` 和 `Cursor` 的生命周期
- 自建 DAO 类封装约 30 个数据访问方法
- 支持复杂 SQL 查询（多条件 WHERE 组合、LIKE 模糊搜索、聚合函数）

### 3. Material Design 3 设计语言

- 采用 Material 3 组件库（`com.google.android.material:material:1.11.0`）
- 大量使用 `MaterialCardView` 卡片式布局
- Chip 组件实现筛选标签
- 自定义渐变背景与圆角样式（21 个 drawable 资源文件）
- 颜色语义化设计（收入绿色 / 支出红色 / 预算超支红色）

### 4. RecyclerView 多适配器应用

项目中使用 3 个 RecyclerView 适配器，展示了不同场景下的列表实现：
- **BillAdapter**：复杂的账单卡片列表（Emoji 图标、颜色映射、多信息展示）
- **CalendarDayAdapter**：7 列网格日历布局（GridLayoutManager），支持日期选中高亮和局部刷新（`notifyItemChanged`）
- **CategoryManageAdapter**：带操作按钮的分类管理列表（编辑、删除回调）

### 5. 无需权限的图片与文件管理

通过 **Storage Access Framework (SAF)** 实现文件操作，无需申请任何运行时权限：
- `ACTION_OPEN_DOCUMENT` 选择图片凭证
- `ACTION_CREATE_DOCUMENT` 导出 CSV 和备份数据库文件
- 使用 Content URI 持久化图片引用（`takePersistableUriPermission`）

### 6. 完善的数据安全保障

- **CSV 导出**：用户可将账单数据导出为标准 CSV 格式，方便在 Excel 中查看
- **数据库完整备份**：通过文件流复制实现 SQLite 数据库的完整冷备份
- **数据恢复**：支持从备份文件恢复全部数据
- **二次确认机制**：数据清除等危险操作均需二次确认

### 7. 内置完整分类体系

- 预置 17 个常用收支分类，每个分类配置了对应的 Emoji 图标和主题色
- 支持用户完全自定义分类（增删改）
- 默认分类保护机制，防止误删导致数据异常

### 8. 丰富的统计分析维度

- 按分类统计当月收支排行（Top 8 进度条展示）
- 当月收支总览
- 历史累计统计
- 记账习惯分析（记账天数、最大单笔支出、最常用分类）
- 月度预算进度监控

---

## 已实现功能

### 账单管理
- [x] 添加收入/支出账单（金额、分类、日期、备注、图片凭证）
- [x] 编辑已有账单
- [x] 删除账单（含确认对话框）
- [x] 账单列表展示（RecyclerView）
- [x] 多条件组合筛选（日期范围 + 收支类型 + 分类 + 月份）
- [x] 关键字模糊搜索
- [x] 筛选结果实时金额汇总
- [x] 账单详情查看

### 分类管理
- [x] 预置 17 个默认收支分类
- [x] 自定义添加分类（Emoji + 名称）
- [x] 编辑分类
- [x] 删除分类（默认分类保护）
- [x] 分类按收支类型分类展示

### 预算管理
- [x] 设置月度预算（SharedPreferences 持久化）
- [x] 预算使用进度实时展示（进度条 + 百分比）
- [x] 预算状态 Emoji 指示（健康/警告/超支）
- [x] 首页预算卡片快速预览

### 统计与分析
- [x] 分类维度收支统计（月度排行）
- [x] 收支类型切换
- [x] 月份筛选
- [x] 当月收支汇总
- [x] 历史累计统计
- [x] 记账习惯分析

### 日历视图
- [x] 月视图日历网格
- [x] 每日收支小计显示
- [x] 日期选中查看详情
- [x] 月份前后导航
- [x] 今日日期高亮

### 数据管理
- [x] CSV 数据导出
- [x] 数据库完整备份
- [x] 数据库恢复
- [x] 数据清除（二次确认）
- [x] 数据概览展示

### UI/UX
- [x] Material Design 3 设计风格
- [x] 底部导航栏（4 Tab + 中央 "+" 按钮）
- [x] 卡片式布局
- [x] 颜色语义化（收入绿/支出红）
- [x] Emoji 图标体系
- [x] 中文本地化（239 个字符串资源）

---

## 后续优化方向

### 架构优化
- [ ] 引入 **MVVM 架构**，使用 `ViewModel` + `LiveData`/`Flow` 解耦 UI 与数据
- [ ] 将 `DatabaseHelper` 改为 **Room 持久化库**，减少模板代码，利用编译时 SQL 校验
- [ ] 使用 **Navigation Component** 管理页面导航，替换手动 Intent 跳转
- [ ] 使用 **Hilt** 或 **Koin** 进行依赖注入，消除重复的数据库实例创建代码
- [ ] 将底部导航栏抽取为独立组件或使用 `BottomNavigationView`

### 功能扩展
- [ ] 添加 **图表可视化**（饼图展示分类占比、折线图展示月度趋势），推荐使用 MPAndroidChart 库
- [ ] 支持 **多账户管理**（现金、银行卡、支付宝、微信等账户维度）
- [ ] 添加 **定期账单 / 周期记账**（如每月固定房租自动生成）
- [ ] 添加 **账单标签系统**（除分类外的自定义标签维度）
- [ ] 支持 **云同步与备份**（如 WebDAV、Google Drive）
- [ ] 添加 **暗黑模式**（Dark Theme）支持
- [ ] 添加 **应用锁**（指纹/面部识别保护隐私）
- [ ] 支持 **多币种** 记账
- [ ] 添加 **语音记账** 功能

### 性能优化
- [ ] 大数量账单场景下使用分页加载（Paging 3）
- [ ] RecyclerView 使用 `ListAdapter` + `DiffUtil` 替代 `notifyDataSetChanged()`
- [ ] 图片凭证使用缩略图加载，避免 OOM（使用 Glide / Coil）
- [ ] 数据库查询在子线程执行，避免阻塞主线程

### 代码质量
- [ ] 统一日期格式化工具类，消除各处重复的 `SimpleDateFormat` 实例化
- [ ] 提取公共的颜色映射逻辑（`categoryToColor` 等）到独立工具类
- [ ] 添加单元测试覆盖 DAO 层
- [ ] 添加 UI 自动化测试

---

## 许可证

本项目为课程设计项目，仅供学习交流使用。

---

## 联系方式

如有问题或建议，欢迎通过项目 Issue 反馈。

---

> **最后更新**：2026 年 6 月
