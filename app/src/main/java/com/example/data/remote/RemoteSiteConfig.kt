package com.example.data.remote

data class RemoteSiteConfig(
  val siteTitle: String = "",
  val siteSubtitle: String = "",
  val noticeText: String = "",
  val latestVersionCode: Int = 1,
  val updateUrl: String = "",
  val updateMessage: String = "",
)
