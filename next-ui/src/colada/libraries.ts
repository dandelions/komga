import { defineMutation, defineQueryOptions, useMutation, useQuery } from '@pinia/colada'
import { clearAllLibraries } from '@/colada/cache'
import { useAppStore } from '@/stores/app'
import { client } from '@/generated/openapi/client.gen'
import {
  komgaAddLibrary,
  komgaDeleteLibraryById,
  komgaGetLibraries,
  komgaLibraryAnalyze,
  komgaLibraryEmptyTrash,
  komgaLibraryRefreshMetadata,
  komgaLibraryScan,
  komgaUpdateLibraryById,
  type LibraryCreationDto,
  type LibraryDto,
} from '@/generated/openapi'
import { STALE_TIME } from '@/types/time'

export {
  type LibraryNavigationNode,
  getLibraryDescendants,
  buildLibraryNavigationNodes,
  findLibraryNavigationPath,
} from '@/composables/libraries'

export const QUERY_KEYS_LIBRARIES = {
  root: ['libraries'] as const,
}

export const librariesQuery = defineQueryOptions({
  key: QUERY_KEYS_LIBRARIES.root,
  query: () => komgaGetLibraries(),
  staleTime: STALE_TIME.LONG,
  gcTime: false,
})

export const useLibraries = () => useQuery(librariesQuery)

export const useCreateLibrary = defineMutation(() => {
  const appStore = useAppStore()
  return useMutation({
    mutation: (library: LibraryCreationDto) =>
      komgaAddLibrary({
        body: library,
      }),
    onSuccess: () => {
      if (appStore.sseUnavailable) clearAllLibraries()
    },
  })
})

export const useUpdateLibrary = defineMutation(() => {
  const appStore = useAppStore()
  return useMutation({
    mutation: (library: LibraryDto) =>
      komgaUpdateLibraryById({
        body: library,
        path: { libraryId: library.id },
      }),
    onSuccess: () => {
      if (appStore.sseUnavailable) clearAllLibraries()
    },
  })
})

export const useDeleteLibrary = defineMutation(() => {
  const appStore = useAppStore()
  return useMutation({
    mutation: (libraryId: string) =>
      komgaDeleteLibraryById({
        path: {
          libraryId: libraryId,
        },
      }),
    onSuccess: () => {
      if (appStore.sseUnavailable) clearAllLibraries()
    },
  })
})

export const useRefreshMetadataLibrary = defineMutation(() =>
  useMutation({
    mutation: (libraryId: string) =>
      komgaLibraryRefreshMetadata({
        path: {
          libraryId: libraryId,
        },
      }),
  }),
)

export const useEmptyTrashLibrary = defineMutation(() =>
  useMutation({
    mutation: (libraryId: string) =>
      komgaLibraryEmptyTrash({
        path: {
          libraryId: libraryId,
        },
      }),
  }),
)

export const useScanLibrary = defineMutation(() =>
  useMutation({
    mutation: ({ libraryId, deep = false, scanOnly = false }: { libraryId: string; deep?: boolean; scanOnly?: boolean }) =>
      komgaLibraryScan({
        path: {
          libraryId: libraryId,
        },
        query: {
          deep: deep,
          scanOnly: scanOnly,
        },
      }),
  }),
)

export const useAnalyzeLibrary = defineMutation(() =>
  useMutation({
    mutation: ({ libraryId, scanMode }: { libraryId: string; scanMode?: 'FULL' | 'MINIMAL' }) =>
      komgaLibraryAnalyze({
        path: {
          libraryId: libraryId,
        },
        query: {
          scanMode,
        },
      }),
  }),
)

export const useHashLibrary = defineMutation(() =>
  useMutation({
    mutation: (libraryId: string) =>
      client.post({
        responseStyle: 'data',
        security: [{ scheme: 'basic', type: 'http' }, { name: 'X-API-Key', type: 'apiKey' }],
        url: '/api/v1/libraries/{libraryId}/hash',
        path: { libraryId },
      }),
  }),
)
