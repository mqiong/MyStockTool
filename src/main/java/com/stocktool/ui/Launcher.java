package com.stocktool.ui;

import javax.swing.*;

/**
 * 程序入口
 */
public class Launcher {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
