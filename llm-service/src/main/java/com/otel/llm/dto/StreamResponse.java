package com.otel.llm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class StreamResponse {
    private String id;
    private String object;
    private long created;
    private String model;
    private Choice[] choices;

    public StreamResponse() {
        this.object = "chat.completion.chunk";
        this.created = System.currentTimeMillis() / 1000;
    }

    public StreamResponse(String id, String model, String content) {
        this();
        this.id = id;
        this.model = model;
        this.choices = new Choice[]{new Choice(0, new Delta(content), "stop")};
    }

    @JsonProperty("id")
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    @JsonProperty("object")
    public String getObject() {
        return object;
    }

    public void setObject(String object) {
        this.object = object;
    }

    @JsonProperty("created")
    public long getCreated() {
        return created;
    }

    public void setCreated(long created) {
        this.created = created;
    }

    @JsonProperty("model")
    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    @JsonProperty("choices")
    public Choice[] getChoices() {
        return choices;
    }

    public void setChoices(Choice[] choices) {
        this.choices = choices;
    }

    public String getContent() {
        if (choices != null && choices.length > 0 && choices[0].getDelta() != null) {
            return choices[0].getDelta().getContent();
        }
        return "";
    }

    public static class Choice {
        private int index;
        private Delta delta;
        private String finishReason;

        public Choice() {}

        public Choice(int index, Delta delta, String finishReason) {
            this.index = index;
            this.delta = delta;
            this.finishReason = finishReason;
        }

        @JsonProperty("index")
        public int getIndex() {
            return index;
        }

        public void setIndex(int index) {
            this.index = index;
        }

        @JsonProperty("delta")
        public Delta getDelta() {
            return delta;
        }

        public void setDelta(Delta delta) {
            this.delta = delta;
        }

        @JsonProperty("finish_reason")
        public String getFinishReason() {
            return finishReason;
        }

        public void setFinishReason(String finishReason) {
            this.finishReason = finishReason;
        }
    }

    public static class Delta {
        private String content;

        public Delta() {}

        public Delta(String content) {
            this.content = content;
        }

        @JsonProperty("content")
        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}