package com.xjcheng.musictageditor.glass.data;

import java.io.Serializable;

public class Song implements Serializable {
    private static final long serialVersionUID = 1;
    public long id;
    public String title = "";
    public String artist = "";
    public String album = "";
    public String path = "";
    public long duration = 0;
    public long size = 0;
    public boolean locked = false;
    public String lockType = "";
    public boolean readonly = false;
    public String format = "";
    public boolean writable = false;
}
