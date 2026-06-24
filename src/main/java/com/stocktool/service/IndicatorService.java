package com.stocktool.service;

import com.stocktool.model.KLineData;

import java.util.List;

/**
 * 技术指标计算服务
 */
public class IndicatorService {

    /**
     * 计算所有技术指标（MA5/10/20、MACD、BOLL）
     *
     * @param list K线数据列表
     */
    public static void calculate(List<KLineData> list) {
        if (list == null || list.isEmpty()) {
            return;
        }

        calculateMA(list);
        calculateMACD(list);
        calculateBoll(list);
    }

    /**
     * 计算 5/10/20 日均线
     */
    private static void calculateMA(List<KLineData> list) {
        for (int i = 0; i < list.size(); i++) {
            // MA5
            if (i >= 4) {
                double sum = 0;
                for (int j = i - 4; j <= i; j++) {
                    sum += list.get(j).getClose();
                }
                list.get(i).setMa5(sum / 5);
            } else {
                list.get(i).setMa5(0);
            }

            // MA10
            if (i >= 9) {
                double sum = 0;
                for (int j = i - 9; j <= i; j++) {
                    sum += list.get(j).getClose();
                }
                list.get(i).setMa10(sum / 10);
            } else {
                list.get(i).setMa10(0);
            }

            // MA20
            if (i >= 19) {
                double sum = 0;
                for (int j = i - 19; j <= i; j++) {
                    sum += list.get(j).getClose();
                }
                list.get(i).setMa20(sum / 20);
            } else {
                list.get(i).setMa20(0);
            }
        }
    }

    /**
     * 计算 MACD 指标
     * DIF = EMA12 - EMA26（MACD线）
     * DEA = EMA9(DIF)（信号线）
     */
    private static void calculateMACD(List<KLineData> list) {
        int size = list.size();
        if (size < 26) {
            // 数据不足26日，无法计算MACD
            for (KLineData k : list) {
                k.setMacd(0);
            }
            return;
        }

        // 计算 EMA12 和 EMA26
        double[] ema12 = new double[size];
        double[] ema26 = new double[size];
        double[] dif = new double[size];

        // EMA12 初始化：前11日用SMA，第12日开始用EMA
        ema12[0] = list.get(0).getClose();
        for (int i = 1; i < size; i++) {
            if (i < 12) {
                // 前11日用简单平均作为初始EMA
                double sum = 0;
                for (int j = 0; j <= i; j++) {
                    sum += list.get(j).getClose();
                }
                ema12[i] = sum / (i + 1);
            } else {
                ema12[i] = list.get(i).getClose() * 2.0 / 13 + ema12[i - 1] * 11.0 / 13;
            }
        }

        // EMA26 初始化
        ema26[0] = list.get(0).getClose();
        for (int i = 1; i < size; i++) {
            if (i < 26) {
                double sum = 0;
                for (int j = 0; j <= i; j++) {
                    sum += list.get(j).getClose();
                }
                ema26[i] = sum / (i + 1);
            } else {
                ema26[i] = list.get(i).getClose() * 2.0 / 27 + ema26[i - 1] * 25.0 / 27;
            }
        }

        // 计算 DIF（MACD线）
        for (int i = 0; i < size; i++) {
            dif[i] = ema12[i] - ema26[i];
        }

        // 计算 DEA（信号线）= DIF 的 9 日 EMA
        double[] dea = new double[size];
        dea[0] = dif[0];
        for (int i = 1; i < size; i++) {
            if (i < 9) {
                double sum = 0;
                for (int j = 0; j <= i; j++) {
                    sum += dif[j];
                }
                dea[i] = sum / (i + 1);
            } else {
                dea[i] = dif[i] * 2.0 / 10 + dea[i - 1] * 8.0 / 10;
            }
        }

        // 写回 MACD 值（柱状图 = 2 * (DIF - DEA)）
        for (int i = 0; i < size; i++) {
            list.get(i).setMacd(2 * (dif[i] - dea[i]));
        }
    }

    /**
     * 计算 20 日布林带（BOLL）
     * 中轨 = MA20
     * 上轨 = MA20 + 2 * 标准差
     * 下轨 = MA20 - 2 * 标准差
     */
    public static void calculateBoll(List<KLineData> list) {
        int size = list.size();
        if (size < 20) {
            for (KLineData k : list) {
                k.setBollUpper(0);
                k.setBollMid(0);
                k.setBollLower(0);
            }
            return;
        }

        for (int i = 0; i < size; i++) {
            if (i < 19) {
                list.get(i).setBollUpper(0);
                list.get(i).setBollMid(0);
                list.get(i).setBollLower(0);
            } else {
                // 计算20日MA20（中轨）
                double sum = 0;
                for (int j = i - 19; j <= i; j++) {
                    sum += list.get(j).getClose();
                }
                double ma20 = sum / 20;

                // 计算标准差
                double variance = 0;
                for (int j = i - 19; j <= i; j++) {
                    double diff = list.get(j).getClose() - ma20;
                    variance += diff * diff;
                }
                double std = Math.sqrt(variance / 20);

                // 设置布林带
                list.get(i).setBollMid(ma20);
                list.get(i).setBollUpper(ma20 + 2 * std);
                list.get(i).setBollLower(ma20 - 2 * std);
            }
        }
    }
}
