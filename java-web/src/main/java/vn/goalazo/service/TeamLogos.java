package vn.goalazo.service;

import java.util.Map;

/** Only project-owned local assets; arbitrary database URLs are never rendered as image sources. */
public final class TeamLogos {
    private TeamLogos() {}
    public static final Map<String,String> BY_CODE = Map.of(
        "PBNT","pbnt.png","CAT","cat.png","CRU","cru.png","NHF","nhf.png","DK","dk.png",
        "VN","vn.png","TS","ts.png","SVKH","svkh.png","KSY","ksy.png","XDS1","xds1.png"
    );
}
