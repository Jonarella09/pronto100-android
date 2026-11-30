#include "utils.h"
#include "gndefs.h"
#include <stdint.h>
#include <string.h>

int32_t ConvertColourCorrectionValue(int32_t nColourCorrection) {
    // Converts the values that are shown the user via the PPD file to the
    // internal values that the driver uses.

    // Note that this is currently only really valid for the Pronto 100

    switch (nColourCorrection) {
        case 0:
            return UICBVAL_ColourCorrection_None;
        case 1:
            return UICBVAL_ColourCorrection_ICC_Internal;
        case 2:
            return UICBVAL_ColourCorrection_Perceptual;
        case 3:
            return UICBVAL_ColourCorrection_Saturation;
        case 4:
            return UICBVAL_ColourCorrection_RelColorimetric;
        case 5:
            return UICBVAL_ColourCorrection_AbsColorimetric;
    }

    return UICBVAL_ColourCorrection_None;
}

/* mc_strncpy
 *
 * A magicard version of strncpy, but ensures the destination is null
 * terminated.
 * This is intended to be a safer strcpy but it trades off no buffer
 * overruns for potential truncation of the copy, if dest
 * is smaller than source.
 *
 * dest - char array to copy to.
 * source - char array to copy from.
 * num_bytes - number of bytes to copy. Should be the size of dest, in bytes.
 */
void mc_strncpy(char dest[], const char *source, const size_t num_bytes) {

    if (num_bytes > 0) {
        strncpy(dest, source, num_bytes);
        dest[num_bytes - 1] = '\0';
    }
    return;
}

int32_t CalculatePrintHeadPower_YMC(PSETTINGS psettings) {

    // 50: no adjustment (power adjust = 0).
    // 0-50: range -32768 to 0.
    // 50-100: range 0 to 10000

    // Multiplier for values less that 50
    float multiplier = 655.34F;

    // For values above 50 use this multiplier to get values from 0 to 10000
    if (psettings->nPrintHeadPower_YMC > 50) {
        multiplier = 200;
    }

    int power =
            (int)((float)(psettings->nPrintHeadPower_YMC - 50) * multiplier);

    return power;
}

char* DecodePrinterModel(int model)
{
    // Takes in a printer model number that is part of the enum
    // of printer models and returns a string of the enum value.

    // Helper macro that returns a string of the value that was
    // passed into the macro.
    #define Model(x) case x: { return #x; }

    switch (model) {
        Model(RIO_TANGO)
        Model(XXL)
        Model(ALTO)
        Model(OPERA)
        Model(TEMPO)
        Model(AVALON)
        Model(DCP100)
        Model(ENDURO)
        Model(MC200)
        Model(PRONTO)
        Model(PRO)
        Model(IDMAKER)
        Model(P4500S)
        Model(P2500S)
        Model(PPC_ID2000)
        Model(PPC_ID2100)
        Model(PPC_ID3100)
        Model(IDM_VALUE)
        Model(IDM_ADVANTAGE)
        Model(IDM_SECURE)
        Model(RIO_PRO_XTENDED)
        Model(FAGOO_P310E)
        Model(ENDURO_PLUS)
        Model(PPC_ID2300)
        Model(IDM_ADVANT_PLUS)
        Model(P4500S_PLUS)
        Model(PPC_ID3300)
        Model(PRIDENTO_PLUS)
        Model(PRIDENTO)
        Model(ING171)
        Model(IDENTITYPRO)
        Model(DOH)
        Model(PRIDENTOPRO)
        Model(PRIDENTOPROXTD)
        Model(ENDURO_3E)
        Model(PPC_ID2350E)
        Model(ILINKCARD_IT2600)
        Model(DOPPIE_100)
        Model(DOPPIE_200)
        Model(DOPPIE_300)
        Model(ESSENTRASOLO)
        Model(ESSENTRAPLUS)
        Model(ESSENTRAPRO)
        Model(PCARD)
        Model(ORPHICARD)
        Model(SCREENCHECK_SC2500)
        Model(SCREENCHECK_SC4500)
        Model(SCREENCHECK_SC6500)
        Model(XR160)
        Model(XR260)
        Model(AUTHENTYS)
        Model(AUTHENTYS_PRO)
        Model(AUTHENTYS_PLUS)
        Model(AUTHENTYS_PRONTO)
        Model(PLASCO_RIOPRO_LE)
        Model(PLASCO_ENDURO_LE)
        Model(JKE700C)
        Model(JKE160C)
        Model(JKE701C)
        Model(PRIDENTO_PLUS_OPEN_DATA)
        Model(PRIDENTO_OPEN_DATA)
        Model(ALPHACARD_PILOT)
        Model(ALPHACARD_COMPASS)
        Model(ALPHACARD_PRO_100)
        Model(ALPHACARD_PRO_500)
        Model(ALPHACARD_PRO_700)
        Model(PRICECARD_PRO_LITE)
        Model(PRICECARD_PRO_DUO)
        Model(PRICECARD_PRO_FLEX)
        Model(PHILOS_DTP_MK_1)
        Model(PHILOS_DTP_MK_2)
        Model(PHILOS_DTP_MK_3)
        Model(TITAN_T3)
        Model(TITAN_T5)
        Model(ELLIADEN_CAROLINE)
        Model(CARDMAKER_260)
        Model(PRONTO_NEO)
        Model(ENDURO_NEO)
        Model(NOVA)
        Model(HELIX)
        Model(PPC_RTP7500W)
        Model(AUTHENTYS_RETRAX)
        Model(SCREENCHECK_SC7500)
        Model(ULTIMA)
        Model(PRO360)
        Model(PRO360_XTD)
        Model(IDM_SECURE_360)
        Model(AUTHENTYS_PRO_360)
        Model(ALPHACARD_PRO_700_360)
        Model(PHILOS_DTP_MK_3_360)
        Model(PLASCO_RIOPRO_LE_360)
        Model(SCREENCHECK_SC6500_360)
        Model(TITAN_T5_360)
        Model(PPC_ID3350E_360)
        Model(PRIDENTO_PRO_360)
        Model(PRIDENTO_PRO_360_XTD)
        Model(PRICECARD_PRO_FLEX_360)
        Model(PRO600)
        Model(CARDMAKER_360)
        Model(ALPHACARD_PRO_750_360)
        Model(PRO360NEO)
        Model(PRO300)
        Model(AUTHENTYS300)
        Model(PRIDENTO300)
        Model(ALPHACARD_PRO_550)
        Model(IDMAKER_EDGE)
        Model(IDMAKER_APEX)
        Model(PPC_ID3000)
        Model(PPC_ID4000)
        Model(PRO500_D)
        Model(PRO500_K)
        Model(BOOD680)
        Model(FAGOOP360E)
        Model(GOODCARDXR260D)
        Model(ING550)
        Model(GOODCARDXR360K)
        Model(DOH300)
        Model(MODEL_MAGICARD_PRONTO_100)
        Model(MODEL_MAGICARD_PRONTO_100_E)
        Model(MODEL_MAGICARD_100_NEO)
        Model(MODEL_IDVILLE_ID_MAKER_VALUE_MB1)
        Model(MODEL_MAGICARD_PRONTO_MB1)
        Model(MODEL_IDVILLE_ID_MAKER_ARC_MB1)
        Model(MODEL_PRICECARD_PRO_100)
        Model(MODEL_MAGICARD_PRICECARDPRO_FLEX_PLUS)
        Model(MODEL_DIGITAL_ID_EASYBADGE_3_0_MB1)
        Model(MODEL_MAGICARD_PRONTO_NEO_MB1)
        Model(MODEL_ALPHACARD_PRO_100_MB1)
        Model(MODEL_GOODCARD_XR160_MB1)
        Model(MODEL_ALPHACARD_PILOT_MB1)
        Model(MODEL_CENTENA_EDGE_MB1)
        Model(MODEL_MAGICARD_300_NEO_MB1)
        Model(MODEL_MAGICARD_600_NEO_MB1)
        Model(MODEL_MAGICARD_D_SUPPORTED_BY_BODNO_MB1)
        Model(MODEL_GUDECARD_XR160PRO_MB1)
        Model(MODEL_MAGICARD_E_PLUS_MB1)
        Model(MODEL_BRADY_PA1100_MB1)
        Model(MODEL_BRADY_PA1300_MB1)
        Model(MODEL_MAGICARD_E_PLUS_NEO_MB1)
        Model(MODEL_BODNO_250X_MB1)
        Model(MODEL_BODNO_400X_MB1)
        Model(MODEL_FAGOO_P380E_MBX)
        Model(MODEL_AUTHENTYS_600_MBX)

        // Add new models here.
    }

    // Not one in the list, return 'unknown'
    return "unknown";
}
