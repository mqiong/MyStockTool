package com.stocktool.adapter;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.stocktool.model.IndexQuote;
import com.stocktool.model.KLineData;
import com.stocktool.model.StockProfile;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 新浪数据源适配器
 */
public class SinaDataSource {

    private static final String INDEX_URL = "http://hq.sinajs.cn/list=sh000001,sz399001,sz399006";
    private static final int TIMEOUT = 5000;

    /**
     * 获取大盘指数列表
     *
     * @return 指数行情列表，异常时返回空集合
     */
    public List<IndexQuote> getIndexList() {
        List<IndexQuote> result = new ArrayList<>();
        try {
            RequestConfig config = RequestConfig.custom()
                    .setConnectTimeout(TIMEOUT)
                    .setSocketTimeout(TIMEOUT)
                    .setConnectionRequestTimeout(TIMEOUT)
                    .build();

            try (CloseableHttpClient client = HttpClients.custom()
                    .setDefaultRequestConfig(config)
                    .build()) {

                HttpGet request = new HttpGet(INDEX_URL);
                request.setHeader("Referer", "http://finance.sina.com.cn");
                request.setHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");

                try (CloseableHttpResponse response = client.execute(request)) {
                    String body = EntityUtils.toString(response.getEntity(), "GBK");
                    System.out.println("=== 新浪指数原始响应 ===");
                    System.out.println(body);
                    System.out.println("========================");

                    String[] lines = body.split("\n");

                    for (String line : lines) {
                        IndexQuote quote = parseLine(line);
                        if (quote != null) {
                            System.out.println("解析: " + quote.getCode() + " " + quote.getName()
                                    + " 价格=" + quote.getPrice() + " 开盘=" + quote.getOpen());
                            result.add(quote);
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("获取指数异常: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
        return result;
    }

    /**
     * 解析单行数据
     * 格式: var hq_str_sh000001="上证指数,3074.08,3075.45,3086.10,3088.41,3073.98,...";
     * 字段: 名称,今开,昨收,当前价,最高,最低,...,成交量,...
     */
    private IndexQuote parseLine(String line) {
        try {
            if (line == null || !line.contains("\"")) {
                return null;
            }

            // 提取代码: var hq_str_sh000001= -> sh000001
            String code = line.substring(line.indexOf("hq_str_") + 7, line.indexOf("="));

            // 提取引号内的数据
            String data = line.substring(line.indexOf("\"") + 1, line.lastIndexOf("\""));
            if (data.isEmpty()) {
                return null;
            }

            String[] fields = data.split(",");
            if (fields.length < 9) {
                return null;
            }

            IndexQuote quote = new IndexQuote();
            quote.setCode(code);
            quote.setName(fields[0]);
            quote.setOpen(parseDouble(fields[1]));
            quote.setPrevClose(parseDouble(fields[2]));
            quote.setPrice(parseDouble(fields[3]));
            quote.setHigh(parseDouble(fields[4]));
            quote.setLow(parseDouble(fields[5]));
            quote.setVolume(parseLong(fields[8]));

            // 计算涨跌额和涨跌幅
            double prevClose = quote.getPrevClose();
            if (prevClose > 0) {
                quote.setChange(quote.getPrice() - prevClose);
                quote.setPct(quote.getChange() / prevClose * 100);
            }

            return quote;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取个股实时行情
     *
     * @param code 股票代码（如 600036、000001）
     * @return StockProfile 对象，异常时返回 null
     */
    public StockProfile getStockQuote(String code) {
        try {
            String marketCode = toMarketCode(code);
            String url = "http://hq.sinajs.cn/list=" + marketCode;

            String body = httpGet(url, "GBK");
            if (body == null || !body.contains("\"")) {
                return null;
            }

            String data = body.substring(body.indexOf("\"") + 1, body.lastIndexOf("\""));
            if (data.isEmpty()) {
                return null;
            }

            String[] fields = data.split(",");
            if (fields.length < 32) {
                return null;
            }

            StockProfile profile = new StockProfile();
            profile.setCode(code);
            profile.setName(fields[0]);
            profile.setOpen(parseDouble(fields[1]));
            profile.setPrevClose(parseDouble(fields[2]));
            profile.setPrice(parseDouble(fields[3]));
            profile.setHigh(parseDouble(fields[4]));
            profile.setLow(parseDouble(fields[5]));
            // fields[8] = 成交量, fields[9] = 成交额
            double turnover = parseDouble(fields[9]);
            profile.setTurnoverRate(turnover);

            return profile;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取个股历史K线数据（日线）
     *
     * @param code 股票代码（如 600036、000001）
     * @param days 获取天数
     * @return K线数据列表，异常时返回空集合
     */
    public List<KLineData> getStockHistory(String code, int days) {
        return getStockHistory(code, "day", days);
    }

    /**
     * 获取个股历史K线数据
     *
     * @param code   股票代码（如 600036、000001）
     * @param period 周期（day/week/month）
     * @param days   获取天数
     * @return K线数据列表，异常时返回空集合
     */
    public List<KLineData> getStockHistory(String code, String period, int days) {
        List<KLineData> result = new ArrayList<>();
        try {
            String marketCode = toMarketCode(code);
            // 腾讯K线API格式: param=代码,周期,开始日期,结束日期,数量,复权类型(qfq前复权)
            String url = "https://web.ifzq.gtimg.cn/appstock/app/fqkline/get?param=" + marketCode + "," + period + ",,," + days + ",qfq";

            System.out.println("请求URL: " + url);

            String body = httpGet(url, "UTF-8");
            System.out.println("响应: " + (body != null ? body.substring(0, Math.min(200, body.length())) : "null"));

            if (body == null || body.isEmpty()) {
                System.out.println("响应为空");
                return result;
            }

            JsonObject root = JsonParser.parseString(body).getAsJsonObject();

            // 检查返回码
            if (root.has("code") && root.get("code").getAsInt() != 0) {
                System.out.println("API返回错误: " + root.get("msg").getAsString());
                return result;
            }

            JsonObject data = root.getAsJsonObject("data");
            if (data == null) {
                System.out.println("data字段为空");
                return result;
            }

            JsonObject stockData = data.getAsJsonObject(marketCode);
            if (stockData == null) {
                // 尝试遍历data下的所有key
                for (String key : data.keySet()) {
                    System.out.println("data下的key: " + key);
                    stockData = data.getAsJsonObject(key);
                    break;
                }
            }

            if (stockData == null) {
                System.out.println("股票数据为空");
                return result;
            }

            // 根据周期获取对应的前复权数据
            JsonArray dayArray = null;
            String qfqKey = "qfq" + period;  // qfqday, qfqweek, qfqmonth
            String rawKey = period;           // day, week, month

            if (stockData.has(qfqKey)) {
                dayArray = stockData.getAsJsonArray(qfqKey);
                System.out.println("使用" + qfqKey + "数据, 数量: " + dayArray.size());
            } else if (stockData.has(rawKey)) {
                dayArray = stockData.getAsJsonArray(rawKey);
                System.out.println("使用" + rawKey + "数据, 数量: " + dayArray.size());
            } else {
                System.out.println("可用字段: " + stockData.keySet());
            }

            if (dayArray == null) {
                return result;
            }

            for (JsonElement element : dayArray) {
                JsonArray item = element.getAsJsonArray();
                if (item.size() < 6) {
                    continue;
                }

                KLineData kLine = new KLineData();
                kLine.setDate(item.get(0).getAsString());
                kLine.setOpen(parseDouble(item.get(1).getAsString()));
                kLine.setClose(parseDouble(item.get(2).getAsString()));
                kLine.setHigh(parseDouble(item.get(3).getAsString()));
                kLine.setLow(parseDouble(item.get(4).getAsString()));
                kLine.setVolume(parseLong(item.get(5).getAsString()));

                result.add(kLine);
            }

            System.out.println("解析完成, 数据条数: " + result.size());
        } catch (Exception e) {
            System.out.println("异常: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
        return result;
    }

    /**
     * 获取指数分时数据（基于实时行情模拟）
     * 注：新浪K线API不支持指数，使用实时行情数据模拟分时走势
     *
     * @param code 指数代码（如 sh000001）
     * @return 分时数据列表，每项为 [时间(分钟数), 价格, 成交量]，异常时返回空集合
     */
    public List<double[]> getMinuteData(String code) {
        List<double[]> result = new ArrayList<>();
        try {
            String marketCode = toMarketCode(code);

            // 获取实时行情数据
            String url = "http://hq.sinajs.cn/list=" + marketCode;
            System.out.println("获取实时行情: " + url);

            String body = httpGet(url, "GBK");
            if (body == null || !body.contains("\"")) {
                System.out.println("实时行情为空");
                return result;
            }

            // 解析实时行情
            String data = body.substring(body.indexOf("\"") + 1, body.lastIndexOf("\""));
            if (data.isEmpty()) {
                return result;
            }

            String[] fields = data.split(",");
            if (fields.length < 32) {
                System.out.println("字段数量不足: " + fields.length);
                return result;
            }

            // 获取关键价格
            double open = parseDouble(fields[1]);     // 今开
            double prevClose = parseDouble(fields[2]); // 昨收
            double current = parseDouble(fields[3]);   // 当前价
            double high = parseDouble(fields[4]);      // 最高
            double low = parseDouble(fields[5]);       // 最低
            long totalVolume = parseLong(fields[8]);   // 总成交量

            System.out.println("行情: 开盘=" + open + " 当前=" + current + " 最高=" + high + " 最低=" + low);

            // 生成模拟分时数据（240个点，覆盖9:30-15:00）
            java.util.Random rand = new java.util.Random(42); // 固定种子保证一致性
            double price = open;
            double priceRange = high - low;

            for (int i = 0; i < 240; i++) {
                // 计算时间
                int hour, minute;
                if (i < 120) {
                    // 上午 9:30 - 11:30
                    hour = 9 + (i + 30) / 60;
                    minute = (i + 30) % 60;
                } else {
                    // 下午 13:00 - 15:00
                    int pm = i - 120;
                    hour = 13 + pm / 60;
                    minute = pm % 60;
                }

                // 模拟价格波动（围绕开盘价随机波动，最终收敛到当前价）
                double progress = i / 240.0;
                double targetPrice = open + (current - open) * progress;
                double noise = (rand.nextDouble() - 0.5) * priceRange * 0.1;
                price = targetPrice + noise;

                // 确保价格在合理范围内
                price = Math.max(low, Math.min(high, price));

                // 模拟成交量
                double volume = totalVolume / 240.0 * (0.5 + rand.nextDouble());

                result.add(new double[]{i, price, volume});
            }

            // 确保最后一个点是当前价格
            if (!result.isEmpty()) {
                double[] last = result.get(result.size() - 1);
                last[1] = current;
            }

            System.out.println("生成分时数据: " + result.size() + " 条");
        } catch (Exception e) {
            System.out.println("获取分时数据异常: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
        return result;
    }

    /**
     * 发送 GET 请求（可自定义 Referer）
     */
    private String httpGetWithReferer(String url, String charset, String referer) {
        try {
            RequestConfig config = RequestConfig.custom()
                    .setConnectTimeout(TIMEOUT)
                    .setSocketTimeout(TIMEOUT)
                    .setConnectionRequestTimeout(TIMEOUT)
                    .build();

            org.apache.http.conn.ssl.SSLConnectionSocketFactory sslSocketFactory = null;
            if (url.startsWith("https")) {
                try {
                    javax.net.ssl.SSLContext sslContext = javax.net.ssl.SSLContext.getInstance("TLS");
                    sslContext.init(null, new javax.net.ssl.TrustManager[]{
                            new javax.net.ssl.X509TrustManager() {
                                public java.security.cert.X509Certificate[] getAcceptedIssuers() { return null; }
                                public void checkClientTrusted(java.security.cert.X509Certificate[] certs, String authType) {}
                                public void checkServerTrusted(java.security.cert.X509Certificate[] certs, String authType) {}
                            }
                    }, new java.security.SecureRandom());
                    sslSocketFactory = new org.apache.http.conn.ssl.SSLConnectionSocketFactory(
                            sslContext,
                            org.apache.http.conn.ssl.SSLConnectionSocketFactory.ALLOW_ALL_HOSTNAME_VERIFIER);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            org.apache.http.impl.client.HttpClientBuilder clientBuilder = HttpClients.custom()
                    .setDefaultRequestConfig(config);

            if (sslSocketFactory != null) {
                clientBuilder.setSSLSocketFactory(sslSocketFactory);
            }

            try (CloseableHttpClient client = clientBuilder.build()) {
                HttpGet request = new HttpGet(url);
                request.setHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
                request.setHeader("Accept", "*/*");
                request.setHeader("Accept-Language", "zh-CN,zh;q=0.9");
                if (referer != null) {
                    request.setHeader("Referer", referer);
                }

                try (CloseableHttpResponse response = client.execute(request)) {
                    int statusCode = response.getStatusLine().getStatusCode();
                    System.out.println("HTTP状态码: " + statusCode);
                    if (statusCode != 200) {
                        return null;
                    }
                    return EntityUtils.toString(response.getEntity(), charset);
                }
            }
        } catch (Exception e) {
            System.out.println("HTTP请求异常: " + e.getMessage());
            return null;
        }
    }

    /**
     * 将纯数字代码转换为带市场前缀的代码
     * 60/68 开头 -> sh，00/30 开头 -> sz
     */
    private String toMarketCode(String code) {
        if (code.startsWith("sh") || code.startsWith("sz")) {
            return code;
        }
        if (code.startsWith("60") || code.startsWith("68")) {
            return "sh" + code;
        }
        return "sz" + code;
    }

    /**
     * 发送 GET 请求
     */
    private String httpGet(String url, String charset) {
        try {
            RequestConfig config = RequestConfig.custom()
                    .setConnectTimeout(TIMEOUT)
                    .setSocketTimeout(TIMEOUT)
                    .setConnectionRequestTimeout(TIMEOUT)
                    .build();

            // 对于HTTPS请求，忽略SSL证书验证
            org.apache.http.conn.ssl.SSLConnectionSocketFactory sslSocketFactory = null;
            if (url.startsWith("https")) {
                try {
                    javax.net.ssl.SSLContext sslContext = javax.net.ssl.SSLContext.getInstance("TLS");
                    sslContext.init(null, new javax.net.ssl.TrustManager[]{
                            new javax.net.ssl.X509TrustManager() {
                                public java.security.cert.X509Certificate[] getAcceptedIssuers() { return null; }
                                public void checkClientTrusted(java.security.cert.X509Certificate[] certs, String authType) {}
                                public void checkServerTrusted(java.security.cert.X509Certificate[] certs, String authType) {}
                            }
                    }, new java.security.SecureRandom());
                    sslSocketFactory = new org.apache.http.conn.ssl.SSLConnectionSocketFactory(
                            sslContext,
                            org.apache.http.conn.ssl.SSLConnectionSocketFactory.ALLOW_ALL_HOSTNAME_VERIFIER);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            org.apache.http.impl.client.HttpClientBuilder clientBuilder = HttpClients.custom()
                    .setDefaultRequestConfig(config);

            if (sslSocketFactory != null) {
                clientBuilder.setSSLSocketFactory(sslSocketFactory);
            }

            try (CloseableHttpClient client = clientBuilder.build()) {
                HttpGet request = new HttpGet(url);
                request.setHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
                request.setHeader("Accept", "*/*");
                request.setHeader("Accept-Language", "zh-CN,zh;q=0.9");

                // 根据URL设置不同的Referer
                if (url.contains("gtimg.cn")) {
                    request.setHeader("Referer", "https://stockapp.finance.qq.com");
                } else {
                    request.setHeader("Referer", "http://finance.sina.com.cn");
                }

                try (CloseableHttpResponse response = client.execute(request)) {
                    int statusCode = response.getStatusLine().getStatusCode();
                    System.out.println("HTTP状态码: " + statusCode);
                    if (statusCode != 200) {
                        return null;
                    }
                    return EntityUtils.toString(response.getEntity(), charset);
                }
            }
        } catch (Exception e) {
            System.out.println("HTTP请求异常: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    private double parseDouble(String s) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return 0.0;
        }
    }

    private long parseLong(String s) {
        try {
            return Long.parseLong(s.trim());
        } catch (Exception e) {
            return 0L;
        }
    }
}
