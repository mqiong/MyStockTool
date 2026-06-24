package com.stocktool.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.stocktool.adapter.SinaDataSource;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 板块行情面板
 */
public class SectorPanel extends JPanel {

    // 东方财富API（备用）
    private static final String EASTMONEY_API = "https://push2.eastmoney.com/api/qt/clist/get?pn=1&pz=20&po=1&np=1&fltt=2&invt=2&fs=m:90+t:2&fields=f12,f14,f2,f3";
    // 新浪板块API
    private static final String SINA_API = "http://vip.stock.finance.sina.com.cn/q/view/newSinaHy.php";

    private JTable sectorTable;
    private DefaultTableModel tableModel;
    private JButton refreshButton;
    private Timer autoRefreshTimer;

    private final MainFrame mainFrame;

    public SectorPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        initComponents();
        loadData();
        startAutoRefresh();
    }

    private void initComponents() {
        // 表格
        String[] columns = {"板块名称", "最新价", "涨跌幅(%)", "市场", "领涨股代码", "领涨股名称"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                // 为数值列返回Double类型，支持正确排序
                if (columnIndex == 1 || columnIndex == 2) {
                    return Double.class;
                }
                return String.class;
            }
        };
        sectorTable = new JTable(tableModel);
        sectorTable.setRowHeight(30);
        sectorTable.getTableHeader().setReorderingAllowed(false);

        // 启用排序
        sectorTable.setAutoCreateRowSorter(true);
        // 设置表头点击排序
        sectorTable.getTableHeader().addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int col = sectorTable.columnAtPoint(e.getPoint());
                if (col == 0 || col == 2) { // 板块名称或涨跌幅列
                    // 排序由TableRowSorter自动处理
                }
            }
        });

        // 点击事件：跳转到个股分析
        sectorTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int viewRow = sectorTable.getSelectedRow();
                    if (viewRow >= 0) {
                        // 转换为模型行号（排序后视图行号与模型行号不同）
                        int modelRow = sectorTable.convertRowIndexToModel(viewRow);
                        String market = (String) tableModel.getValueAt(modelRow, 3); // 市场
                        String code = (String) tableModel.getValueAt(modelRow, 4);    // 股票代码
                        if (code != null && !code.isEmpty() && market != null) {
                            // 跳转到个股分析页
                            mainFrame.navigateToStockAnalysis(code);
                        }
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(sectorTable);
        add(scrollPane, BorderLayout.CENTER);

        // 底部按钮
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        refreshButton = new JButton("刷新数据");
        refreshButton.addActionListener(e -> loadData());
        buttonPanel.add(refreshButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    /**
     * 加载板块数据
     */
    public void loadData() {
        refreshButton.setEnabled(false);
        refreshButton.setText("加载中...");

        new SwingWorker<List<Object[]>, Void>() {
            @Override
            protected List<Object[]> doInBackground() {
                return fetchSectorData();
            }

            @Override
            protected void done() {
                try {
                    List<Object[]> data = get();
                    tableModel.setRowCount(0);
                    for (Object[] row : data) {
                        tableModel.addRow(row);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(SectorPanel.this,
                            "加载板块数据失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                } finally {
                    refreshButton.setEnabled(true);
                    refreshButton.setText("刷新数据");
                }
            }
        }.execute();
    }

    /**
     * 获取板块数据（尝试多个API）
     */
    private List<Object[]> fetchSectorData() {
        List<Object[]> result = new ArrayList<>();

        // 尝试东方财富API
        result = fetchFromEastMoney();
        if (!result.isEmpty()) {
            System.out.println("从东方财富获取板块数据: " + result.size() + " 条");
            return result;
        }

        // 尝试新浪API
        result = fetchFromSina();
        if (!result.isEmpty()) {
            System.out.println("从新浪获取板块数据: " + result.size() + " 条");
            return result;
        }

        // 返回模拟数据
        System.out.println("所有API失败，使用模拟数据");
        return getMockData();
    }

    /**
     * 从东方财富API获取板块数据
     */
    private List<Object[]> fetchFromEastMoney() {
        List<Object[]> result = new ArrayList<>();
        try {
            CloseableHttpClient client = HttpClients.createDefault();
            HttpGet request = new HttpGet(EASTMONEY_API);
            request.setHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
            request.setHeader("Referer", "https://quote.eastmoney.com");

            try (CloseableHttpResponse response = client.execute(request)) {
                String body = EntityUtils.toString(response.getEntity(), "UTF-8");
                if (body == null || body.isEmpty()) {
                    return result;
                }

                JsonObject root = JsonParser.parseString(body).getAsJsonObject();
                if (root.has("data") && !root.get("data").isJsonNull()) {
                    JsonObject data = root.getAsJsonObject("data");
                    if (data.has("diff") && data.getAsJsonArray("diff") != null) {
                        JsonArray diff = data.getAsJsonArray("diff");
                        for (JsonElement element : diff) {
                            JsonObject item = element.getAsJsonObject();
                            String name = item.has("f14") ? item.get("f14").getAsString() : "";
                            double price = item.has("f2") ? item.get("f2").getAsDouble() : 0;
                            double change = item.has("f3") ? item.get("f3").getAsDouble() : 0;
                            String leaderCode = item.has("f12") ? item.get("f12").getAsString() : "";

                            // 拆分市场和代码
                            String market = "";
                            String code = leaderCode;
                            if (leaderCode.length() > 2) {
                                String prefix = leaderCode.substring(0, 2);
                                code = leaderCode.substring(2);
                                market = "sh".equals(prefix) ? "沪" : "sz".equals(prefix) ? "深" : prefix;
                            }

                            result.add(new Object[]{
                                    name,
                                    price,
                                    change,
                                    market,
                                    code,
                                    ""
                            });
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("东方财富API失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 从新浪API获取板块数据
     */
    private List<Object[]> fetchFromSina() {
        List<Object[]> result = new ArrayList<>();
        try {
            CloseableHttpClient client = HttpClients.createDefault();
            HttpGet request = new HttpGet(SINA_API);
            request.setHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
            request.setHeader("Referer", "http://finance.sina.com.cn");

            try (CloseableHttpResponse response = client.execute(request)) {
                String body = EntityUtils.toString(response.getEntity(), "GBK");
                if (body == null || body.isEmpty()) {
                    return result;
                }

                // 提取JSON部分: var S_Finance_bankuai_sinaindustry = {...}
                int start = body.indexOf("{");
                int end = body.lastIndexOf("}");
                if (start < 0 || end < 0) {
                    return result;
                }

                String jsonStr = body.substring(start, end + 1);
                JsonObject root = JsonParser.parseString(jsonStr).getAsJsonObject();

                // 遍历每个板块
                for (String key : root.keySet()) {
                    try {
                        String value = root.get(key).getAsString();
                        String[] fields = value.split(",");

                        // 格式: key,板块名称,数量,价格,涨跌幅,涨跌额,成交量,成交额,领涨股代码,领涨股价格,领涨股涨幅,领涨股涨跌,领涨股名称
                        if (fields.length >= 12) {
                            String name = fields[1];           // 板块名称
                            double price = parseDouble(fields[3]);  // 板块价格
                            double change = parseDouble(fields[4]); // 涨跌幅
                            String leaderFullCode = fields[8]; // 领涨股代码 (如 sz300093)
                            String leaderName = fields.length > 12 ? fields[12] : ""; // 领涨股名称

                            // 拆分市场和代码
                            String market = "";
                            String leaderCode = leaderFullCode;
                            if (leaderFullCode.length() > 2) {
                                String marketPrefix = leaderFullCode.substring(0, 2); // sz, sh
                                leaderCode = leaderFullCode.substring(2); // 300093
                                // 转换为中文
                                if ("sh".equals(marketPrefix)) {
                                    market = "沪";
                                } else if ("sz".equals(marketPrefix)) {
                                    market = "深";
                                } else {
                                    market = marketPrefix;
                                }
                            }

                            result.add(new Object[]{
                                    name,
                                    price,
                                    change,
                                    market,
                                    leaderCode,
                                    leaderName
                            });
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("新浪API失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 模拟数据（当所有API都失败时）
     */
    private List<Object[]> getMockData() {
        List<Object[]> mockData = new ArrayList<>();
        mockData.add(new Object[]{"银行", 1234.56, 1.25, "沪", "600036", "招商银行"});
        mockData.add(new Object[]{"白酒", 5678.90, 2.30, "沪", "600519", "贵州茅台"});
        mockData.add(new Object[]{"新能源", 3456.78, -0.85, "深", "300750", "宁德时代"});
        mockData.add(new Object[]{"医药", 2345.67, 0.45, "沪", "600276", "恒瑞医药"});
        mockData.add(new Object[]{"半导体", 4567.89, -1.20, "深", "002049", "紫光国微"});
        mockData.add(new Object[]{"房地产", 1890.12, 0.68, "深", "000002", "万科A"});
        mockData.add(new Object[]{"证券", 2100.34, 1.56, "沪", "600030", "中信证券"});
        mockData.add(new Object[]{"汽车", 3200.45, -0.32, "沪", "600104", "上汽集团"});
        mockData.add(new Object[]{"人工智能", 4800.67, 3.21, "深", "002230", "科大讯飞"});
        mockData.add(new Object[]{"光伏", 2900.89, -2.10, "沪", "601012", "隆基绿能"});
        return mockData;
    }

    /**
     * 解析double值
     */
    private double parseDouble(String s) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return 0.0;
        }
    }

    /**
     * 启动定时刷新
     */
    public void startAutoRefresh() {
        // 默认10秒刷新一次
        if (autoRefreshTimer != null) {
            autoRefreshTimer.stop();
        }
        autoRefreshTimer = new Timer(10000, e -> loadData());
        autoRefreshTimer.start();
    }

    /**
     * 停止定时刷新
     */
    public void stopAutoRefresh() {
        if (autoRefreshTimer != null) {
            autoRefreshTimer.stop();
        }
    }
}
