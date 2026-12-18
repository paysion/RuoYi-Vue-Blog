package com.ruoyi.blog.common;

import com.ruoyi.blog.article.domain.BlogArticle;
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
    }
}