package com.stocktool.model;

/**
 * K线数据（含技术指标）
 */
public class KLineData {
    private String date;
    private double open;
    private double high;
    private double low;
    private double close;
    private double volume;

    // 均线
    private double ma5;
    private double ma10;
    private double ma20;

    // 技术指标
    private double macd;
    private double rsi;

    // 布林带
    private double bollUpper;
    private double bollMid;
    private double bollLower;

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public double getOpen() { return open; }
    public void setOpen(double open) { this.open = open; }

    public double getHigh() { return high; }
    public void setHigh(double high) { this.high = high; }

    public double getLow() { return low; }
    public void setLow(double low) { this.low = low; }

    public double getClose() { return close; }
    public void setClose(double close) { this.close = close; }

    public double getVolume() { return volume; }
    public void setVolume(double volume) { this.volume = volume; }

    public double getMa5() { return ma5; }
    public void setMa5(double ma5) { this.ma5 = ma5; }

    public double getMa10() { return ma10; }
    public void setMa10(double ma10) { this.ma10 = ma10; }

    public double getMa20() { return ma20; }
    public void setMa20(double ma20) { this.ma20 = ma20; }

    public double getMacd() { return macd; }
    public void setMacd(double macd) { this.macd = macd; }

    public double getRsi() { return rsi; }
    public void setRsi(double rsi) { this.rsi = rsi; }

    public double getBollUpper() { return bollUpper; }
    public void setBollUpper(double bollUpper) { this.bollUpper = bollUpper; }

    public double getBollMid() { return bollMid; }
    public void setBollMid(double bollMid) { this.bollMid = bollMid; }

    public double getBollLower() { return bollLower; }
    public void setBollLower(double bollLower) { this.bollLower = bollLower; }
}
