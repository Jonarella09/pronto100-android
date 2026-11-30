/* SPDX-License-Identifier: GPL-2.0-or-later */
#pragma once
#include "cups.h"
typedef struct { unsigned Duplex, LeadingEdge, NumCopies, Orientation, cupsHeight, cupsBytesPerLine; } cups_page_header2_t;
typedef struct { FILE *file; int header_read; } cups_raster_t;
typedef int cups_mode_t;
#define CUPS_RASTER_READ 0
cups_raster_t *cupsRasterOpen(int, cups_mode_t);
unsigned cupsRasterReadHeader2(cups_raster_t *, cups_page_header2_t *);
unsigned cupsRasterReadPixels(cups_raster_t *,unsigned char *,unsigned);
void cupsRasterClose(cups_raster_t *);
