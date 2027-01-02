package com.zfwear.jadeliquid.theme;

/** 皮肤来源：默认跟随服务器菜单主题文件。 */
public enum SkinMode {
    AUTO("跟随服务器菜单"),
    DARK("深色"),
    LIGHT("浅色");

    public final String label;

    SkinMode(String label) {
        this.label = label;
    }
}
