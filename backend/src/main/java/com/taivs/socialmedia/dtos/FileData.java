package com.taivs.socialmedia.dtos;

import org.springframework.core.io.Resource;

public record FileData(String contentType, Resource resource) {
}

