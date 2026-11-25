package com.daijia.common;

import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

/** 分页返回：records / total / page / size / pages */
public class PageResult<T> {
    private List<T> records;
    private long total;
    private long page;
    private long size;
    private long pages;

    public static <T> PageResult<T> of(IPage<T> p) {
        PageResult<T> r = new PageResult<>();
        r.records = p.getRecords();
        r.total = p.getTotal();
        r.page = p.getCurrent();
        r.size = p.getSize();
        r.pages = p.getPages();
        return r;
    }

    public static <T> PageResult<T> of(List<T> list, long total, long page, long size) {
        PageResult<T> r = new PageResult<>();
        r.records = list; r.total = total; r.page = page; r.size = size;
        r.pages = size == 0 ? 0 : (total + size - 1) / size;
        return r;
    }

    public List<T> getRecords() { return records; }
    public long getTotal() { return total; }
    public long getPage() { return page; }
    public long getSize() { return size; }
    public long getPages() { return pages; }
}
