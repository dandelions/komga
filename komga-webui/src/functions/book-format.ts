import {BookFormat, MediaDto} from '@/types/komga-books'
import {lowerCase} from 'lodash'

export function getBookFormatFromMedia(media: MediaDto): BookFormat {
  if (media.mediaType === 'text/markdown') return {type: 'Markdown', color: '#607D8B'}
  switch (media.mediaType) {
    case 'application/x-rar-compressed':
    case 'application/x-rar-compressed; version=4':
      return {type: 'CBR', color: '#03A9F4'}
    case 'application/zip':
      return {type: 'CBZ', color: '#4CAF50'}
    case 'application/pdf':
      return {type: 'PDF', color: '#FF5722'}
    case 'image/vnd.djvu':
    case 'image/x-djvu':
    case 'application/x-djvu':
      return {type: 'DJVU', color: '#795548'}
    case 'application/epub+zip':
      return media.epubIsKepub ? {type: 'KEPUB', color: '#ff5ab1'} : {type: 'EPUB', color: '#ff5ab1'}
    case 'application/x-mobipocket-ebook':
      return {type: 'MOBI', color: '#607D8B'}
    case 'application/vnd.amazon.mobi8-ebook':
      return {type: 'AZW3', color: '#607D8B'}
    case 'application/x-rar-compressed; version=5':
      return {type: 'RAR5', color: '#000000'}
    case 'text/plain':
      return {type: 'Markdown', color: '#607D8B'}
    default:
      return {type: media.mediaType, color: '#000000'}
  }
}

export function getBookFormatFromMediaType(mediaType: string): BookFormat {
  if (mediaType === 'text/markdown') return {type: 'Markdown', color: '#607D8B'}
  switch (mediaType) {
    case 'application/x-rar-compressed':
    case 'application/x-rar-compressed; version=4':
      return {type: 'CBR', color: '#03A9F4'}
    case 'application/zip':
      return {type: 'CBZ', color: '#4CAF50'}
    case 'application/pdf':
      return {type: 'PDF', color: '#FF5722'}
    case 'image/vnd.djvu':
    case 'image/x-djvu':
    case 'application/x-djvu':
      return {type: 'DJVU', color: '#795548'}
    case 'application/epub+zip':
      return {type: 'EPUB', color: '#ff5ab1'}
    case 'application/x-mobipocket-ebook':
      return {type: 'MOBI', color: '#607D8B'}
    case 'application/vnd.amazon.mobi8-ebook':
      return {type: 'AZW3', color: '#607D8B'}
    case 'application/x-rar-compressed; version=5':
      return {type: 'RAR5', color: '#000000'}
    default:
      return {type: mediaType, color: '#000000'}
  }
}

export function getBookReadRouteFromMedia(media: MediaDto): string {
  if (media.markdownDocument) return 'read-markdown'
  switch (lowerCase(media.mediaProfile)) {
    case 'epub':
      return media.epubDivinaCompatible ? 'read-book' : 'read-epub'
    default:
      return 'read-book'
  }
}
