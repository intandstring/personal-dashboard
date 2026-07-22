package com.dashboard.modules.links;

public record TagDto(Long id, String name, String color) {

    static TagDto from(Tag tag) {
        return new TagDto(tag.getId(), tag.getName(), tag.getColor());
    }
}
