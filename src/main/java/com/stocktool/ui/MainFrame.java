package com.stocktool.ui;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.stocktool.adapter.SinaDataSource;
import com.stocktool.model.IndexQuote;
import com.stocktool.model.KLineData;
import com.stocktool.model.StockProfile;
import com.stocktool.service.IndicatorService;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.DateAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.CombinedDomainXYPlot;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.CandlestickRenderer;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.xy.DefaultHighLowDataset;
import org.jfree.data.xy.XYDataset;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * 主界面
 */
public class MainFrame extends JFrame {

    private JTabbedPane tabbedPane;
    private JTable indexTable;
    private DefaultTableModel indexTableModel;
    private JButton refreshButton;

    // 板块相关
    private SectorPanel sectorPanel;

    // 自选股相关
    private DefaultListModel<String> watchlistModel;
    private JList<String> watchlistJList;

    private JTextField stockCodeField;
    private JButton analyzeButton;
    private JTextArea infoArea;
    private ChartPanel chartPanel;

    // 周期选择
    private JRadioButton dayRadio;
    private JRadioButton weekRadio;
    private JRadioButton monthRadio;
    private String currentPeriod = "day";
    private String currentStockCode = "";

    private final SinaDataSource sinaDataSource = new SinaDataSource();

    public MainFrame() {
        setTitle("MyStockTool - 股票分析工具");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        initComponents();
        loadIndexData();
    }

    private void initComponents() {
        tabbedPane = new JTabbedPane();
        tabbedPane.addTab("大盘指数", createIndexPanel());
        tabbedPane.addTab("板块行情", createSectorPanel());
        tabbedPane.addTab("⭐ 自选股", createWatchlistPanel());
        tabbedPane.addTab("个股分析", createStockPanel());

        add(tabbedPane);
    }

    /**
     * 板块行情标签页
     */
    private JPanel createSectorPanel() {
        sectorPanel = new SectorPanel(this);
        return sectorPanel;
    }

    /**
     * 第一页：大盘指数表格 + 刷新按钮
     */
    private JPanel createIndexPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 表格
        String[] columns = {"代码", "名称", "最新价", "涨跌额", "涨跌幅(%)", "开盘", "最高", "最低", "昨收", "成交量"};
        indexTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        indexTable = new JTable(indexTableModel);
        indexTable.setRowHeight(30);
        indexTable.getTableHeader().setReorderingAllowed(false);

        JScrollPane scrollPane = new JScrollPane(indexTable);
        panel.add(scrollPane, BorderLayout.CENTER);

        // 刷新按钮
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        refreshButton = new JButton("刷新数据");
        refreshButton.addActionListener(e -> {
            loadIndexData();
            if (sectorPanel != null) {
                sectorPanel.loadData();
            }
        });
        buttonPanel.add(refreshButton);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * 自选股标签页
     */
    private JPanel createWatchlistPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 顶部：添加股票输入区域
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        topPanel.add(new JLabel("股票代码:"));
        JTextField addCodeField = new JTextField(10);
        addCodeField.setToolTipText("输入6位数字代码，如 600036");
        topPanel.add(addCodeField);
        JButton addBtn = new JButton("添加");
        addBtn.addActionListener(e -> {
            String code = addCodeField.getText().trim();
            if (code.matches("\\d{6}")) {
                addToWatchlist(code);
                addCodeField.setText("");
            } else {
                JOptionPane.showMessageDialog(this, "请输入6位数字股票代码", "提示", JOptionPane.WARNING_MESSAGE);
            }
        });
        topPanel.add(addBtn);
        panel.add(topPanel, BorderLayout.NORTH);

        // 列表模型和JList
        watchlistModel = new DefaultListModel<>();
        watchlistJList = new JList<>(watchlistModel);
        watchlistJList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        watchlistJList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // 双击事件：填入股票代码并自动分析
        watchlistJList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String selected = watchlistJList.getSelectedValue();
                    if (selected != null && !selected.isEmpty()) {
                        String code = extractCode(selected);
                        SwingUtilities.invokeLater(() -> {
                            stockCodeField.setText(code);
                            tabbedPane.setSelectedIndex(3); // 切换到个股分析页（索引3）
                            analyzeStock();
                        });
                    }
                }
            }
        });

        // 右键菜单：删除
        JPopupMenu popupMenu = new JPopupMenu();
        JMenuItem deleteItem = new JMenuItem("删除");
        deleteItem.addActionListener(e -> {
            String selected = watchlistJList.getSelectedValue();
            if (selected != null) {
                String code = extractCode(selected);
                removeFromWatchlist(code);
            }
        });
        popupMenu.add(deleteItem);

        watchlistJList.setComponentPopupMenu(popupMenu);
        watchlistJList.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    int index = watchlistJList.locationToIndex(e.getPoint());
                    if (index >= 0) {
                        watchlistJList.setSelectedIndex(index);
                    }
                }
            }
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    int index = watchlistJList.locationToIndex(e.getPoint());
                    if (index >= 0) {
                        watchlistJList.setSelectedIndex(index);
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(watchlistJList);
        panel.add(scrollPane, BorderLayout.CENTER);

        // 底部按钮
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshWatchlistBtn = new JButton("刷新列表");
        refreshWatchlistBtn.addActionListener(e -> loadWatchlist());
        buttonPanel.add(refreshWatchlistBtn);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        // 加载数据
        loadWatchlist();

        return panel;
    }

    /**
     * 从 config.json 加载自选股列表（含股票名称）
     */
    private void loadWatchlist() {
        List<String> codes = readWatchlistFromConfig();
        watchlistModel.clear();
        watchlistModel.addElement("加载中...");

        new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() {
                List<String> displayList = new ArrayList<>();
                for (String code : codes) {
                    try {
                        StockProfile profile = sinaDataSource.getStockQuote(code);
                        if (profile != null && profile.getName() != null && !profile.getName().isEmpty()) {
                            displayList.add(code + " - " + profile.getName());
                        } else {
                            displayList.add(code);
                        }
                    } catch (Exception e) {
                        displayList.add(code);
                    }
                }
                return displayList;
            }

            @Override
            protected void done() {
                try {
                    List<String> list = get();
                    watchlistModel.clear();
                    for (String item : list) {
                        watchlistModel.addElement(item);
                    }
                } catch (Exception e) {
                    watchlistModel.clear();
                    for (String code : codes) {
                        watchlistModel.addElement(code);
                    }
                }
            }
        }.execute();
    }

    /**
     * 从显示格式 "code - name" 中提取股票代码
     */
    private String extractCode(String displayText) {
        if (displayText.contains(" - ")) {
            return displayText.substring(0, displayText.indexOf(" - ")).trim();
        }
        return displayText.trim();
    }

    /**
     * 读取 config.json 中的 watchlist
     */
    private List<String> readWatchlistFromConfig() {
        List<String> defaultList = Arrays.asList("600036", "000858");
        try {
            InputStreamReader reader = new InputStreamReader(
                    getClass().getClassLoader().getResourceAsStream("config.json"),
                    StandardCharsets.UTF_8);
            JsonObject root = new Gson().fromJson(reader, JsonObject.class);
            reader.close();

            if (root != null && root.has("watchlist")) {
                JsonArray array = root.getAsJsonArray("watchlist");
                List<String> result = new ArrayList<>();
                for (int i = 0; i < array.size(); i++) {
                    result.add(array.get(i).getAsString());
                }
                return result;
            }
        } catch (Exception e) {
            System.out.println("读取 config.json 失败: " + e.getMessage());
        }
        return defaultList;
    }

    /**
     * 添加股票到自选股列表
     */
    private void addToWatchlist(String code) {
        List<String> list = readWatchlistFromConfig();
        if (list.contains(code)) {
            JOptionPane.showMessageDialog(this, code + " 已在自选股中", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        list.add(code);
        saveWatchlistToConfig(list);
        loadWatchlist();
    }

    /**
     * 从自选股列表删除股票
     */
    private void removeFromWatchlist(String code) {
        List<String> list = readWatchlistFromConfig();
        list.remove(code);
        saveWatchlistToConfig(list);
        loadWatchlist();
    }

    /**
     * 保存 watchlist 到 config.json
     */
    private void saveWatchlistToConfig(List<String> watchlist) {
        try {
            // 读取现有配置
            JsonObject root;
            try {
                InputStreamReader reader = new InputStreamReader(
                        getClass().getClassLoader().getResourceAsStream("config.json"),
                        StandardCharsets.UTF_8);
                root = new Gson().fromJson(reader, JsonObject.class);
                reader.close();
            } catch (Exception e) {
                root = new JsonObject();
            }

            if (root == null) {
                root = new JsonObject();
            }

            // 更新 watchlist
            JsonArray array = new JsonArray();
            for (String code : watchlist) {
                array.add(code);
            }
            root.add("watchlist", array);

            // 确保其他字段存在
            if (!root.has("refreshInterval")) {
                root.addProperty("refreshInterval", 10);
            }
            if (!root.has("colorScheme")) {
                root.addProperty("colorScheme", "red_green");
            }

            // 写入文件
            String path = getClass().getClassLoader().getResource("config.json").getPath();
            // 处理Windows路径
            if (path.startsWith("/")) {
                path = path.substring(1);
            }
            java.io.FileWriter writer = new java.io.FileWriter(path, false);
            new Gson().toJson(root, writer);
            writer.close();

            System.out.println("配置已保存: " + path);
        } catch (Exception e) {
            System.out.println("保存 config.json 失败: " + e.getMessage());
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "保存配置失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * 第二页：个股分析
     */
    private JPanel createStockPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 顶部：输入区域 + 周期选择
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        topPanel.add(new JLabel("股票代码:"));
        stockCodeField = new JTextField(15);
        stockCodeField.setToolTipText("例如: sh600519, sz000001");
        topPanel.add(stockCodeField);
        analyzeButton = new JButton("分析");
        analyzeButton.addActionListener(e -> analyzeStock());
        topPanel.add(analyzeButton);

        // 周期选择单选按钮
        topPanel.add(new JLabel("    周期:"));
        dayRadio = new JRadioButton("日线", true);
        weekRadio = new JRadioButton("周线");
        monthRadio = new JRadioButton("月线");
        ButtonGroup periodGroup = new ButtonGroup();
        periodGroup.add(dayRadio);
        periodGroup.add(weekRadio);
        periodGroup.add(monthRadio);
        topPanel.add(dayRadio);
        topPanel.add(weekRadio);
        topPanel.add(monthRadio);

        // 周期切换事件
        ActionListener periodListener = e -> {
            if (dayRadio.isSelected()) {
                currentPeriod = "day";
            } else if (weekRadio.isSelected()) {
                currentPeriod = "week";
            } else {
                currentPeriod = "month";
            }
            // 如果已有股票代码，自动重新加载
            if (!currentStockCode.isEmpty()) {
                analyzeStock(currentStockCode);
            }
        };
        dayRadio.addActionListener(periodListener);
        weekRadio.addActionListener(periodListener);
        monthRadio.addActionListener(periodListener);

        panel.add(topPanel, BorderLayout.NORTH);

        // 中间：图表区域
        chartPanel = new ChartPanel(null);
        chartPanel.setPreferredSize(new Dimension(900, 450));
        panel.add(chartPanel, BorderLayout.CENTER);

        // 底部：信息文本区
        infoArea = new JTextArea(8, 40);
        infoArea.setEditable(false);
        infoArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane infoScroll = new JScrollPane(infoArea);
        panel.add(infoScroll, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * 加载大盘指数数据
     */
    private void loadIndexData() {
        refreshButton.setEnabled(false);
        refreshButton.setText("加载中...");

        new SwingWorker<List<IndexQuote>, Void>() {
            @Override
            protected List<IndexQuote> doInBackground() {
                return sinaDataSource.getIndexList();
            }

            @Override
            protected void done() {
                try {
                    List<IndexQuote> list = get();
                    indexTableModel.setRowCount(0);
                    DecimalFormat df = new DecimalFormat("#,##0.00");

                    for (IndexQuote q : list) {
                        indexTableModel.addRow(new Object[]{
                                q.getCode(),
                                q.getName(),
                                df.format(q.getPrice()),
                                df.format(q.getChange()),
                                df.format(q.getPct()),
                                df.format(q.getOpen()),
                                df.format(q.getHigh()),
                                df.format(q.getLow()),
                                df.format(q.getPrevClose()),
                                String.format("%,d", q.getVolume())
                        });
                    }

                    // 默认选中第一行（上证指数）
                    if (indexTable.getRowCount() > 0) {
                        indexTable.setRowSelectionInterval(0, 0);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "加载失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                } finally {
                    refreshButton.setEnabled(true);
                    refreshButton.setText("刷新数据");
                }
            }
        }.execute();
    }

    /**
     * 导航到个股分析页面（供板块面板调用）
     */
    public void navigateToStockAnalysis(String code) {
        SwingUtilities.invokeLater(() -> {
            stockCodeField.setText(code);
            // 切换到个股分析标签页（索引为3）
            tabbedPane.setSelectedIndex(3);
            analyzeStock(code);
        });
    }

    /**
     * 分析个股（后台线程）
     */
    private void analyzeStock() {
        String code = stockCodeField.getText().trim();
        if (code.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入股票代码", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        analyzeStock(code);
    }

    /**
     * 分析指定股票（后台线程）
     */
    private void analyzeStock(String code) {
        currentStockCode = code;
        stockCodeField.setText(code);

        final String stockCode = code; // final变量供内部类使用

        analyzeButton.setEnabled(false);
        analyzeButton.setText("分析中...");
        infoArea.setText("正在加载数据，请稍候...\n");

        new SwingWorker<String, Void>() {
            private StockProfile profile;
            private List<KLineData> kLineList;

            @Override
            protected String doInBackground() {
                StringBuilder debug = new StringBuilder();
                String periodName = currentPeriod.equals("day") ? "日线" :
                        currentPeriod.equals("week") ? "周线" : "月线";

                // 获取个股实时行情
                profile = sinaDataSource.getStockQuote(stockCode);
                debug.append("实时行情: ").append(profile != null ? profile.getName() : "获取失败").append("\n");

                // 获取历史K线数据（根据周期）
                kLineList = sinaDataSource.getStockHistory(stockCode, currentPeriod, 120);
                debug.append("周期: ").append(periodName).append("  历史数据: ").append(kLineList.size()).append(" 条\n");

                return debug.toString();
            }

            @Override
            protected void done() {
                try {
                    String debugInfo = get();
                    infoArea.setText(debugInfo + "\n");

                    if (kLineList == null || kLineList.isEmpty()) {
                        infoArea.append("未获取到K线数据，请检查股票代码。\n");
                        infoArea.append("测试URL: https://web.ifzq.gtimg.cn/appstock/app/fqkline/get?param=sh" + stockCode + ",day,,,120\n");
                        return;
                    }

                    // 计算技术指标
                    IndicatorService.calculate(kLineList);

                    // 显示信息
                    displayStockInfo(stockCode, profile, kLineList);

                    // 绘制K线图（使用股票名称，如果获取失败则使用代码）
                    String stockName = (profile != null && profile.getName() != null && !profile.getName().isEmpty())
                            ? profile.getName() : stockCode;
                    drawCandlestickChart(stockName, kLineList);

                } catch (Exception ex) {
                    infoArea.setText("分析失败: " + ex.getMessage() + "\n");
                    ex.printStackTrace();
                } finally {
                    analyzeButton.setEnabled(true);
                    analyzeButton.setText("分析");
                }
            }
        }.execute();
    }

    /**
     * 显示股票分析信息
     */
    private void displayStockInfo(String code, StockProfile profile, List<KLineData> list) {
        StringBuilder sb = new StringBuilder();

        // 显示实时行情
        if (profile != null) {
            sb.append(String.format("股票代码: %s  名称: %s\n", profile.getCode(), profile.getName()));
            sb.append(String.format("最新价: %.2f  今开: %.2f  最高: %.2f  最低: %.2f\n",
                    profile.getPrice(), profile.getOpen(), profile.getHigh(), profile.getLow()));
            sb.append("─".repeat(50)).append("\n");
        } else {
            sb.append(String.format("股票代码: %s\n", code));
        }

        sb.append(String.format("历史数据: %d 条\n", list.size()));
        sb.append("─".repeat(50)).append("\n");

        // 显示最后一条数据的技术指标
        KLineData latest = list.get(list.size() - 1);
        sb.append(String.format("最新收盘价: %.2f\n", latest.getClose()));
        sb.append(String.format("MA5:  %.2f\n", latest.getMa5()));
        sb.append(String.format("MA10: %.2f\n", latest.getMa10()));
        sb.append(String.format("MA20: %.2f\n", latest.getMa20()));
        sb.append(String.format("MACD: %.4f\n", latest.getMacd()));

        infoArea.setText(sb.toString());
    }

    /**
     * 绘制K线图 + 均线
     */
    private void drawCandlestickChart(String stockName, List<KLineData> list) {
        int size = list.size();

        Date[] dates = new Date[size];
        double[] high = new double[size];
        double[] low = new double[size];
        double[] open = new double[size];
        double[] close = new double[size];
        double[] volume = new double[size];

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

        for (int i = 0; i < size; i++) {
            KLineData k = list.get(i);
            try {
                dates[i] = sdf.parse(k.getDate());
            } catch (Exception e) {
                dates[i] = new Date();
            }
            high[i] = k.getHigh();
            low[i] = k.getLow();
            open[i] = k.getOpen();
            close[i] = k.getClose();
            volume[i] = k.getVolume();
        }

        // K线数据集
        DefaultHighLowDataset candlestickDataset = new DefaultHighLowDataset(
                stockName, dates, high, low, open, close, volume);

        // 创建K线渲染器
        CandlestickRenderer candlestickRenderer = new CandlestickRenderer();
        candlestickRenderer.setSeriesPaint(0, Color.RED);

        // 创建日期轴
        DateAxis dateAxis = new DateAxis("日期");
        dateAxis.setAutoRange(true);

        // K线Y轴
        NumberAxis priceAxis = new NumberAxis("价格");
        priceAxis.setAutoRangeIncludesZero(false);

        // K线图层
        XYPlot candlestickPlot = new XYPlot(candlestickDataset, dateAxis, priceAxis, candlestickRenderer);

        // 均线数据集（MA5 和 MA20）
        XYDataset maDataset = createMADataset(list);
        XYLineAndShapeRenderer lineRenderer = new XYLineAndShapeRenderer(true, false);
        lineRenderer.setSeriesPaint(0, Color.BLUE);    // MA5
        lineRenderer.setSeriesPaint(1, Color.ORANGE);   // MA20
        lineRenderer.setSeriesStroke(0, new BasicStroke(1.5f));
        lineRenderer.setSeriesStroke(1, new BasicStroke(1.5f));

        // 在同一坐标系叠加均线
        candlestickPlot.setDataset(1, maDataset);
        candlestickPlot.setRenderer(1, lineRenderer);

        // 布林带数据集
        XYDataset bollDataset = createBollDataset(list);
        XYLineAndShapeRenderer bollRenderer = new XYLineAndShapeRenderer(true, false);
        // 虚线样式
        float[] dashPattern = {5.0f, 5.0f};
        BasicStroke dashedStroke = new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, dashPattern, 0.0f);
        bollRenderer.setSeriesPaint(0, Color.RED);     // 上轨
        bollRenderer.setSeriesPaint(1, Color.BLUE);    // 中轨
        bollRenderer.setSeriesPaint(2, Color.GREEN);   // 下轨
        bollRenderer.setSeriesStroke(0, dashedStroke);
        bollRenderer.setSeriesStroke(1, dashedStroke);
        bollRenderer.setSeriesStroke(2, dashedStroke);

        // 叠加布林带
        candlestickPlot.setDataset(2, bollDataset);
        candlestickPlot.setRenderer(2, bollRenderer);

        // 获取周期名称
        String periodName = currentPeriod.equals("day") ? "日线" :
                currentPeriod.equals("week") ? "周线" : "月线";

        // 创建图表
        JFreeChart chart = new JFreeChart(
                stockName + " " + periodName + " K线图",
                JFreeChart.DEFAULT_TITLE_FONT,
                candlestickPlot,
                true
        );

        chartPanel.setChart(chart);
        chartPanel.repaint();
    }

    /**
     * 创建均线数据集
     */
    private XYDataset createMADataset(List<KLineData> list) {
        org.jfree.data.xy.XYSeries ma5Series = new org.jfree.data.xy.XYSeries("MA5");
        org.jfree.data.xy.XYSeries ma20Series = new org.jfree.data.xy.XYSeries("MA20");

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

        for (int i = 0; i < list.size(); i++) {
            KLineData k = list.get(i);
            try {
                long time = sdf.parse(k.getDate()).getTime();
                if (k.getMa5() > 0) {
                    ma5Series.add(time, k.getMa5());
                }
                if (k.getMa20() > 0) {
                    ma20Series.add(time, k.getMa20());
                }
            } catch (Exception ignored) {
            }
        }

        org.jfree.data.xy.XYSeriesCollection dataset = new org.jfree.data.xy.XYSeriesCollection();
        dataset.addSeries(ma5Series);
        dataset.addSeries(ma20Series);
        return dataset;
    }

    /**
     * 创建布林带数据集
     */
    private XYDataset createBollDataset(List<KLineData> list) {
        org.jfree.data.xy.XYSeries upperSeries = new org.jfree.data.xy.XYSeries("上轨");
        org.jfree.data.xy.XYSeries midSeries = new org.jfree.data.xy.XYSeries("中轨");
        org.jfree.data.xy.XYSeries lowerSeries = new org.jfree.data.xy.XYSeries("下轨");

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

        for (int i = 0; i < list.size(); i++) {
            KLineData k = list.get(i);
            try {
                long time = sdf.parse(k.getDate()).getTime();
                if (k.getBollUpper() > 0) {
                    upperSeries.add(time, k.getBollUpper());
                }
                if (k.getBollMid() > 0) {
                    midSeries.add(time, k.getBollMid());
                }
                if (k.getBollLower() > 0) {
                    lowerSeries.add(time, k.getBollLower());
                }
            } catch (Exception ignored) {
            }
        }

        org.jfree.data.xy.XYSeriesCollection dataset = new org.jfree.data.xy.XYSeriesCollection();
        dataset.addSeries(upperSeries);
        dataset.addSeries(midSeries);
        dataset.addSeries(lowerSeries);
        return dataset;
    }

}
