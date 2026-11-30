/* SPDX-License-Identifier: GPL-2.0-or-later */
#pragma once
#include <stdio.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
typedef struct { char *name, *value; } cups_option_t;
int cupsParseOptions(const char *, int, cups_option_t **);
void cupsFreeOptions(int, cups_option_t *);
