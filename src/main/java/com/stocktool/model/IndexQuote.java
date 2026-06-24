package com.stocktool.model;

/**
 * 指数行情数据
 */
public class IndexQuote {
    private String code;
    private String name;
    private double price;
    private double change;
    private double pct;
    private double open;
    private double high;
    private double low;
    private double prevClose;
    private long volume;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public double getChange() { return change; }
    public void setChange(double change) { this.change = change; }

    public double getPct() { return pct; }
    public void setPct(double pct) { this.pct = pct; }

    public double getOpen() { return open; }
    public void setOpen(double open) { this.open = open; }

    public double getHigh() { return high; }
    public void setHigh(double high) { this.high = high; }

    public double getLow() { return low; }
    public void setLow(double low) { this.low = low; }

    public double getPrevClose() { return prevClose; }
    public void setPrevClose(double prevClose) { this.prevClose = prevClose; }

    public long getVolume() { return volume; }
    public void setVolume(long volume) { this.volume = volume; }
}
