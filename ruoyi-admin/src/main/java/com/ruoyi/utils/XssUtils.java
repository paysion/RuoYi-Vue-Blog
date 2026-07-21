package com.ruoyi.utils;

import com.ruoyi.blog_article.domain.BlogArticle;
import org.springframework.stereotype.Component;

@Component
public class XssUtils {

    public String escape(String input) {
        if (input == null) return null;
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }

    public void escape(BlogArticle article) {
        if (article == null) return;
        article.setTitle(escape(article.getTitle()));
        article.setSummary(escape(article.getSummary()));
        // 文章内容不转义，保留富文本 HTML 标签
        article.setCategory(escape(article.getCategory()));
        article.setCategoryName(escape(article.getCategoryName()));
    }
}