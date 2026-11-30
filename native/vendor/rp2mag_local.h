#include "debug_utils.h"
#include "rp2mag.h"

STATIC size_t track_to_xml(char output[], const struct Rp2MagTrack *track);

STATIC void rp2mag_set_defaults(struct Rp2Mag *mag);

STATIC void
rp2mag_extract_raw_track_data_from_string(struct Rp2MagTrack tracks[],
                                          char              *options_string);

STATIC void rp2mag_raw_track_to_settings(struct Rp2Mag *mag);

STATIC void rp2mag_encode_tracks(struct Rp2Mag *mag);
