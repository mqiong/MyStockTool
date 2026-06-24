# MyStockTool - A股股票分析工具

一款基于 Java Swing 开发的桌面端股票分析工具，提供大盘监控、个股分析、自选股管理、板块行情等功能。

## 功能特性

### 大盘监控
- 实时展示上证指数、深证成指、创业板指行情
- 显示最新价、涨跌幅、成交量等关键数据
- 一键刷新功能

### 板块行情
- 展示行业板块实时涨跌幅排行
- 支持按板块名称、涨跌幅排序
- 双击板块自动跳转领涨股分析
- 10秒自动刷新

### 自选股管理
- 从配置文件加载自选股列表
- 显示股票代码和名称
- 支持添加/删除自选股（右键菜单）
- 双击直接进入个股分析

### 个股深度分析
- 实时行情数据（名称、价格、涨跌幅）
- 技术指标面板（MA5/10/20、MACD）
- K线图 + 均线 + 布林带叠加显示
- 支持日线、周线、月线周期切换

### 技术指标
- **MA**：5日、10日、20日移动平均线
- **MACD**：12/26/9 参数，DIF/DEA/柱状图
- **BOLL**：20日布林带（上轨、中轨、下轨）

## 技术栈

| 组件 | 技术 | 版本 |
|------|------|------|
| JDK | OpenJDK | 25 |
| 构建 | Maven | 3.8+ |
| GUI | Swing | JDK内置 |
| 图表 | JFreeChart | 1.5.4 |
| HTTP | Apache HttpClient | 4.5.14 |
| JSON | Gson | 2.10.1 |

## 快速开始

### 环境要求

- JDK 17 或更高版本
- Maven 3.8+

### 编译运行

```bash
# 克隆项目
git clone <repository-url>
cd MyStockTool

# 编译打包
mvn clean package -DskipTests

# 运行
java -jar target/MyStockTool-1.0-SNAPSHOT-jar-with-dependencies.jar
```

### 打包成 exe（Windows）

```bash
# 需要 JDK 14+（含 jpackage）
build.bat
```

生成文件：`output/MyStockTool/MyStockTool.exe`（内嵌 JRE，无需安装 Java）

## 项目结构

```
MyStockTool/
├── pom.xml
├── build.bat
├── README.md
└── src/main/
    ├── java/com/stocktool/
    │   ├── model/          # 数据模型
    │   │   ├── IndexQuote.java
    │   │   ├── StockProfile.java
    │   │   └── KLineData.java
    │   ├── adapter/        # 数据源
    │   │   └── SinaDataSource.java
    │   ├── service/        # 计算服务
    │   │   └── IndicatorService.java
    │   └── ui/             # 界面
    │       ├── Launcher.java
    │       ├── MainFrame.java
    │       └── SectorPanel.java
    └── resources/
        └── config.json
```

## 配置文件

`src/main/resources/config.json`：

```json
{
  "watchlist": ["600036", "000858", "600519", "000002", "002415"],
  "refreshInterval": 10,
  "colorScheme": "red_green"
}
```

| 字段 | 说明 |
|------|------|
| watchlist | 自选股代码列表 |
| refreshInterval | 自动刷新间隔（秒） |
| colorScheme | 配色方案（预留） |

## 数据来源

- **实时行情**：新浪财经 API
- **历史K线**：腾讯财经 API
- **板块数据**：新浪财经 API（东方财富备用）

所有接口均为公开免费接口，无需鉴权。

## 界面预览

```
┌─────────────────────────────────────────────────────────────┐
│  [大盘指数]  [板块行情]  [⭐自选股]  [个股分析]              │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│   大盘指数: 上证 4110.81  深证 16051.32  创业板 4251.42      │
│                                                             │
│   板块行情: 银行 +1.25%  白酒 +2.30%  半导体 -1.20%         │
│                                                             │
│   个股分析: 招商银行 (600036)                                │
│   ┌─────────────────────────────────────────┐               │
│   │     ╱╲    MA5 ─── MA20 ─── BOLL ---    │               │
│   │    ╱  ╲                                 │               │
│   │ ──╱────╲────── K线图 ──────────────     │               │
│   │  ╱      ╲                               │               │
│   └─────────────────────────────────────────┘               │
│   MA5: 35.20  MA10: 35.08  MA20: 34.95  MACD: 0.0325       │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

## 许可证

MIT License

## 致谢

- [JFreeChart](https://www.jfree.org/jfreechart/) - Java 图表库
- [Apache HttpClient](https://hc.apache.org/) - HTTP 客户端
- [Gson](https://github.com/google/gson) - JSON 处理库
- 新浪财经、腾讯财经 - 数据接口
