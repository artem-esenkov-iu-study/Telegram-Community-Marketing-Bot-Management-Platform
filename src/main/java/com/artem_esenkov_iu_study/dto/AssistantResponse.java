package com.artem_esenkov_iu_study.dto;

public record AssistantResponse(

    String answer, Source source

) {

    public enum Source {LOCAL, CACHE, GEMINI, SHARED, FALLBACK}

}
