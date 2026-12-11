package com.example.kmp.core.network

import kotlinx.serialization.Serializable

/** Rick and Morty API pagination envelope: `{ "info": {...}, "results": [...] }`. */
@Serializable
public data class PageInfoDto(
    val count: Int,
    val pages: Int,
    val next: String? = null,
    val prev: String? = null,
)

@Serializable
public data class PagedResponseDto<T>(
    val info: PageInfoDto,
    val results: List<T>,
)

/** Extracts `page` from a `next` URL such as `https://.../character?page=3&name=rick`. */
public fun PageInfoDto.nextPageNumber(): Int? =
    next?.substringAfter("page=", missingDelimiterValue = "")?.substringBefore('&')?.toIntOrNull()
