export const LibrariesAction = {
  Reorder: 'REORDER',
  ScanAll: 'SCAN_ALL',
  ScanAllOnly: 'SCAN_ALL_ONLY',
  EmptyTrashAll: 'EMPTY_TRASH_ALL',
} as const

export type LibrariesAction = (typeof LibrariesAction)[keyof typeof LibrariesAction]
