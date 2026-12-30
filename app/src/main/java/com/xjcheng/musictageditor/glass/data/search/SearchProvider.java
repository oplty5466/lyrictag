package com.xjcheng.musictageditor.glass.data.search;

import com.xjcheng.musictageditor.glass.data.MusicApi;
import java.util.List;

/**
 * 单个在线音乐检索源的统一契约。
 * 新增音源时只需实现该接口并注册到 MusicSearchService，无需改动页面代码。
 */
public interface SearchProvider {
    /** 稳定标识，用于日志与缓存键。 */
    String id();

    /** 按关键词检索并返回统一的结果模型。 */
    List<MusicApi.Result> search(String keyword, int offset, int limit) throws Exception;
}