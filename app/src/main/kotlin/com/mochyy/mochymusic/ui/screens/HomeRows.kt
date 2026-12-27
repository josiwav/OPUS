package com.mochyy.mochymusic.ui.screens

import com.mochyy.mochymusic.db.entities.LocalItem
import com.mochyy.mochymusic.db.entities.Playlist

/** Prefer the existing OPUS order. Local history can fill vacancies independently of feed loading. */
internal fun homeShortcuts(vararg sources: List<LocalItem>?): List<LocalItem> =
    sources.asSequence()
        .flatMap { it.orEmpty().asSequence() }
        .filterNot { it is Playlist && (it.id == "liked" || it.songCount == 0) }
        .distinctBy { it.javaClass to it.id }
        .take(4)
        .toList()
