package org.gotson.komga.interfaces.api.rest.dto

import org.gotson.komga.domain.model.Library

enum class ScanModeDto {
  FULL,
  MINIMAL,
}

fun ScanModeDto.toDomain() = when (this) {
  ScanModeDto.FULL -> Library.ScanMode.FULL
  ScanModeDto.MINIMAL -> Library.ScanMode.MINIMAL
}

fun Library.ScanMode.toDto() = when (this) {
  Library.ScanMode.FULL -> ScanModeDto.FULL
  Library.ScanMode.MINIMAL -> ScanModeDto.MINIMAL
}
