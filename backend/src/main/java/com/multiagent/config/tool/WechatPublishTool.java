package com.multiagent.config.tool;

import com.multiagent.entity.ToolEntity;

public class WechatPublishTool {
    public static ToolTemplate getTemplate() {
        return ToolTemplate.builder()
                .name("发布微信公众号")
                .description("发布文章到微信公众号平台")
                .functionName("wechat_official_publish")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_WECHAT)
                .provider("wechat")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"title\":{\"type\":\"string\",\"description\":\"文章标题\"},\"content\":{\"type\":\"string\",\"description\":\"文章内容(HTML格式)\"},\"author\":{\"type\":\"string\",\"description\":\"作者\"},\"digest\":{\"type\":\"string\",\"description\":\"摘要\"},\"thumb_media_id\":{\"type\":\"string\",\"description\":\"封面图媒体ID\"},\"show_cover_pic\":{\"type\":\"integer\",\"description\":\"是否显示封面(0/1)\",\"default\":1},\"content_source_url\":{\"type\":\"string\",\"description\":\"原文链接\"},\"need_open_comment\":{\"type\":\"integer\",\"description\":\"是否开启评论(0/1)\",\"default\":0},\"only_fans_can_comment\":{\"type\":\"integer\",\"description\":\"仅粉丝可评论(0/1)\",\"default\":0}},\"required\":[\"title\",\"content\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"media_id\":{\"type\":\"string\"},\"article_url\":{\"type\":\"string\"},\"msg_data_id\":{\"type\":\"string\"}}}")
                .version("1.0.0")
                .build();
    }
}
