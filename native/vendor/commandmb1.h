#ifndef __COMMANDMB1_H__
#define __COMMANDMB1_H__

#include "magigen.h"

void OutputPro360HeaderCommand(PDEVDATA            pdev,
                               cups_page_header2_t header,
                               PSETTINGS           psettings,
                               bool                bFrontPage);

#endif // __COMMANDMB1_H__
