package net.gamatron.ujr.api.bitmap;
/** Copied native bitmap block geometry. Row pitch is ceil(width/blockWidth)*blockBytes. */
public record UlBitmapFormatInfo(int blockWidth,int blockHeight,int blockBytes) {}
