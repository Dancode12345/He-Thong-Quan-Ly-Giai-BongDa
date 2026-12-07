package vn.goalazo.service;

import java.util.Map;

/** Whitelisted local logos from the original Khánh Hòa and reference demonstration datasets. */
public final class TeamLogos {
    private TeamLogos() {}
    public static final Map<String,String> BY_CODE=Map.ofEntries(
        Map.entry("PBNT","pbnt.png"),
        Map.entry("CAT","cat.png"),
        Map.entry("CRU","cru.png"),
        Map.entry("NHF","nhf.png"),
        Map.entry("DK","dk.png"),
        Map.entry("VN","vn.png"),
        Map.entry("TS","ts.png"),
        Map.entry("SVKH","svkh.png"),
        Map.entry("KSY","ksy.png"),
        Map.entry("XDS1","xds1.png"),
        Map.entry("LQ10-11","LQ10-11.jpg"),
        Map.entry("K24","K24.jpg"),
        Map.entry("K23","K23.jpg"),
        Map.entry("K15","K15.jpg"),
        Map.entry("K8","K8.jpg"),
        Map.entry("K16","demo14-k16.svg"),
        Map.entry("K21","demo14-k21.svg"),
        Map.entry("FTN","FTN.jpg"),
        Map.entry("FQD","QD.jpg"),
        Map.entry("CSV","CSV.jpg"),
        Map.entry("K22","K22.jpg"),
        Map.entry("K25","K25.jpg"),
        Map.entry("K17","demo14-k17.svg"),
        Map.entry("K18","demo14-k18.svg")
    );
}
