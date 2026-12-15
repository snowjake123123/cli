package com.huake.erp.flashnote.service.summary;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * AI 云记纪要的数据结构，以及把 jh-ai 返回的纪要 JSON 解析成草稿
 *
 * @author kian
 * @since 2026-11-12
 */
public final class SummaryTypes {

    private SummaryTypes() {
    }

    public static class Draft {
        private String topic;
        private String summary;
        private List<String> keyPoints;
        private List<Todo> todos;
        private String engine;

        public String getTopic() {
            return topic;
        }

        public void setTopic(String topic) {
            this.topic = topic;
        }

        public String getSummary() {
            return summary;
        }

        public void setSummary(String summary) {
            this.summary = summary;
        }

        public List<String> getKeyPoints() {
            return keyPoints;
        }

        public void setKeyPoints(List<String> keyPoints) {
            this.keyPoints = keyPoints;
        }

        public List<Todo> getTodos() {
            return todos;
        }

        public void setTodos(List<Todo> todos) {
            this.todos = todos;
        }

        public String getEngine() {
            return engine;
        }

        public void setEngine(String engine) {
            this.engine = engine;
        }
    }

    public static class Todo {
        private String content;
        private String owner;
        private String deadline;

        public Todo() {
        }

        public Todo(String content, String owner, String deadline) {
            this.content = content;
            this.owner = owner;
            this.deadline = deadline;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }

        public String getOwner() {
            return owner;
        }

        public void setOwner(String owner) {
            this.owner = owner;
        }

        public String getDeadline() {
            return deadline;
        }

        public void setDeadline(String deadline) {
            this.deadline = deadline;
        }
    }

    /**
     * 模型输出是否像 JSON（去掉代码块标记后以花括号开头）
     *
     * @param content 模型输出
     * @return 是否像 JSON
     */
    public static boolean looksLikeJson(String content) {
        String text = StrUtil.nullToEmpty(content).replace("```json", "").replace("```", "").trim();
        return text.startsWith("{");
    }

    /**
     * 把模型输出的纪要 JSON（topic、summary、keyPoints、todos）解析成草稿。
     *
     * @param content  模型输出
     * @param engine   引擎标识
     * @return 纪要草稿
     */
    public static Draft parseDraft(String content, String engine) {
        content = content.replace("```json", "").replace("```", "").trim();
        // 模型偶尔会在 JSON 前后带说明文字，截取最外层花括号区间
        int startIdx = content.indexOf('{');
        int endIdx = content.lastIndexOf('}');
        if (startIdx >= 0 && endIdx > startIdx) {
            content = content.substring(startIdx, endIdx + 1);
        }

        JSONObject result = JSON.parseObject(content);
        Draft draft = new Draft();
        draft.setEngine(engine);
        draft.setTopic(result.getString("topic"));
        draft.setSummary(result.getString("summary"));

        List<String> points = new ArrayList<>();
        JSONArray kp = result.getJSONArray("keyPoints");
        if (kp != null) {
            for (int i = 0; i < kp.size(); i++) {
                Object raw = kp.get(i);
                if (raw == null) {
                    continue;
                }
                points.add(raw instanceof String ? (String) raw : JSON.toJSONString(raw));
            }
        }
        draft.setKeyPoints(points);

        List<Todo> todos = new ArrayList<>();
        JSONArray td = result.getJSONArray("todos");
        if (td != null) {
            for (int i = 0; i < td.size(); i++) {
                Object raw = td.get(i);
                if (raw == null) {
                    continue;
                }
                // 部分模型会把待办输出成纯文本数组，这里按 content 兜住
                if (raw instanceof String) {
                    todos.add(new Todo((String) raw, null, null));
                    continue;
                }
                JSONObject item = td.getJSONObject(i);
                if (item == null) {
                    continue;
                }
                String contentText = StrUtil.blankToDefault(item.getString("content"), item.getString("task"));
                String owner = StrUtil.blankToDefault(item.getString("owner"), item.getString("assignee"));
                String deadline = StrUtil.blankToDefault(item.getString("deadline"), item.getString("time"));
                todos.add(new Todo(contentText, owner, deadline));
            }
        }
        draft.setTodos(todos);

        return draft;
    }
}
