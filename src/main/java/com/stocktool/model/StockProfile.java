package com.stocktool.model;

/**
 * 股票基本资料
 */
public class StockProfile {
    private String code;
    private String name;
    private double price;
    private double open;
    private double high;
    private double low;
    private double prevClose;
    private double pe;
    private double pb;
    private double totalMv;
    private double turnoverRate;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public double getOpen() { return open; }
    public void setOpen(double open) { this.open = open; }

    public double getHigh() { return high; }
    public void setHigh(double high) { this.high = high; }

    public double getLow() { return low; }
    public void setLow(double low) { this.low = low; }

    public double getPrevClose() { return prevClose; }
    public void setPrevClose(double prevClose) { this.prevClose = prevClose; }

    public double getPe() { return pe; }
    public void setPe(double pe) { this.pe = pe; }

    public double getPb() { return pb; }
    public void setPb(double pb) { this.pb = pb; }

    public double getTotalMv() { return totalMv; }
    public void setTotalMv(double totalMv) { this.totalMv = totalMv; }

    public double getTurnoverRate() { return turnoverRate; }
    public void setTurnoverRate(double turnoverRate) { this.turnoverRate = turnoverRate; }
}
