/* SPDX-License-Identifier: GPL-2.0-or-later */
#pragma once
#include "cups.h"
typedef struct { char choice[128], text[256], code[1024]; } ppd_choice_t;
typedef struct { char keyword[128], text[256], defchoice[128]; ppd_choice_t selected; } ppd_option_t;
typedef struct { int model_number, count; ppd_option_t options[128]; } ppd_file_t;
ppd_file_t *ppdOpenFile(const char *);
void ppdClose(ppd_file_t *);
void ppdMarkDefaults(ppd_file_t *);
ppd_option_t *ppdFindOption(ppd_file_t *,const char *);
ppd_choice_t *ppdFindChoice(ppd_option_t *,const char *);
ppd_choice_t *ppdFindMarkedChoice(ppd_file_t *,const char *);
int cupsMarkOptions(ppd_file_t *,int,cups_option_t *);
