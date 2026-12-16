export const LibraryAction = {
  Scan: 'SCAN',
  ScanDeep: 'SCAN_DEEP',
  ScanOnly: 'SCAN_ONLY',
  Edit: 'EDIT',
  RefreshMetadata: 'REFRESH_METADATA',
  Analyze: 'ANALYZE',
  AnalyzeMinimal: 'ANALYZE_MINIMAL',
  Delete: 'DELETE',
  EmptyTrash: 'EMPTY_TRASH',
} as const

export type LibraryAction = (typeof LibraryAction)[keyof typeof LibraryAction]
