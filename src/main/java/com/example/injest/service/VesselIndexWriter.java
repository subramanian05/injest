package com.example.injest.service;

import org.opensearch.action.update.UpdateRequest;
import org.opensearch.action.delete.DeleteRequest;
import org.opensearch.action.bulk.BulkProcessor;
import org.opensearch.common.xcontent.XContentType;
import org.opensearch.index.VersionType;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class VesselIndexWriter {

	private final BulkProcessor bulkProcessor;
	private final String indexAlias = "vessels-write";

	public VesselIndexWriter(BulkProcessor bulkProcessor) {
		this.bulkProcessor = bulkProcessor;
	}

	public void upsertRows(List<Map<String, Object>> rows) {
		final int batchSize = 2000;
		for (int i = 0; i < rows.size(); i += batchSize) {
			int end = Math.min(i + batchSize, rows.size());
			for (Map<String, Object> row : rows.subList(i, end)) {
				String id = computeDocId(row);
				Map<String, Object> doc = transform(row);
				UpdateRequest ur = new UpdateRequest(indexAlias, id)
					.doc(doc, XContentType.JSON)
					.docAsUpsert(true);

				Long version = computeExternalVersion(row);
				if (version != null && version > 0) {
					ur.version(version).versionType(VersionType.EXTERNAL);
				}
				bulkProcessor.add(ur);
			}
		}
	}

	public void deleteById(String docId) {
		bulkProcessor.add(new DeleteRequest(indexAlias, docId));
	}

	private String computeDocId(Map<String, Object> r) {
		Object mmsi = r.get("MMSI_NBR");
		if (mmsi != null) return "mmsi:" + mmsi;
		Object imo = r.get("IMO_NBR");
		if (imo != null) return "imo:" + imo;
		Object cs = r.get("CALL_SIGN_NBR");
		return cs != null ? "cs:" + cs : UUID.randomUUID().toString();
	}

	private Long computeExternalVersion(Map<String, Object> r) {
		Object utc = r.get("DTTM_UTC_NBR");
		if (utc instanceof Number) return ((Number) utc).longValue() * 1000L;
		Object etl = r.get("ETL_DTTM");
		if (etl instanceof java.util.Date) return ((java.util.Date) etl).getTime();
		return null;
	}

	private Map<String, Object> transform(Map<String, Object> r) {
		Map<String, Object> d = new HashMap<>();

		putLong(d, "mmsi", r.get("MMSI_NBR"));
		putLong(d, "imo", r.get("IMO_NBR"));
		putStr(d, "callSign", r.get("CALL_SIGN_NBR"));

		putDate(d, "fixTime", r.get("FIX_DTTM"));
		putDouble(d, "latitude", r.get("LATUD_MEAS"));
		putDouble(d, "longitude", r.get("LNGTUD_MEAS"));
		if (d.get("latitude") != null && d.get("longitude") != null) {
			d.put("position", Map.of("lat", d.get("latitude"), "lon", d.get("longitude")));
		}

		putDouble(d, "heading", r.get("VSL_HDG_MEAS"));
		putDouble(d, "speedOverGround", r.get("SPED_OVER_GRND_MEAS"));
		putInt(d, "width", r.get("VSL_WDT_MEAS"));
		putInt(d, "length", r.get("VSL_LGTH_MEAS"));
		putDouble(d, "draught", r.get("VSL_DRGHT_MEAS"));
		putStr(d, "name", r.get("VSL_NAME_TXT"));
		putStr(d, "destination", r.get("VSL_DEST_TXT"));
		putDate(d, "etaTime", r.get("ETA_DTTM"));
		putStr(d, "statusCode", r.get("VSL_STUS_CD"));
		putStr(d, "typeCode", r.get("VSL_TYP_CD"));
		putStr(d, "extraInfo", r.get("XTRA_INFO_TXT"));
		putDate(d, "etlTime", r.get("ETL_DTTM"));

		putLong(d, "aliasImo", r.get("ALIAS_IMO_NBR"));
		putLong(d, "aliasMmsi", r.get("ALIAS_MMSI_NBR"));
		putStr(d, "aliasCallSign", r.get("ALIAS_CALL_SIGN_NBR"));
		putInt(d, "aisVersion", r.get("AIS_VRSN_NBR"));
		putInt(d, "ageMinutes", r.get("AGE_MINS_NBR"));
		putInt(d, "bandFlag", r.get("BAND_FLG_NBR"));
		putInt(d, "dte", r.get("DTE_NBR"));
		putInt(d, "lengthBow", r.get("LGTH_BW_NBR"));
		putInt(d, "lengthStern", r.get("LGTH_STRN_NBR"));
		putInt(d, "positionAccuracy", r.get("POSTN_ACCRCY_NBR"));
		putInt(d, "positionFixType", r.get("POSTN_FIX_TYP_NBR"));
		putInt(d, "raimFlag", r.get("RAIM_FLG_NBR"));
		putInt(d, "radioStatus", r.get("RADIO_STUS_NBR"));
		putDate(d, "receivedTime", r.get("RCVD_DTTM"));
		putInt(d, "regional", r.get("REGNL_NBR"));
		putInt(d, "regional2", r.get("REGNL2_NBR"));
		putInt(d, "repeatIndicator", r.get("RPT_IND_NBR"));
		putDouble(d, "rateOfTurn", r.get("ROT_NBR"));
		putInt(d, "spare", r.get("SPARE_NBR"));
		putInt(d, "spare2", r.get("SPARE2_NBR"));
		putLong(d, "utcSeconds", r.get("DTTM_UTC_NBR"));
		putInt(d, "widthPort", r.get("WDT_PRT_NBR"));
		putInt(d, "widthStarboard", r.get("WDT_STRBD_NBR"));
		putStr(d, "anomalous", r.get("ANMLOS_TXT"));
		putDouble(d, "courseOverGround", r.get("COG_NBR"));
		putInt(d, "deadweightTonnage", r.get("DWT_NBR"));
		putStr(d, "destinationTidied", r.get("DSTN_TDED_TXT"));
		putInt(d, "imoVerified", r.get("IMO_VRFD_NBR"));
		putInt(d, "inSTS", r.get("INSTS_NBR"));
		putStr(d, "lastPortCode", r.get("LPC_CD_NBR"));
		putDate(d, "lastStaticUpdateTime", r.get("LST_STATIC_UPD_RCVD_DTTM"));
		putStr(d, "msgType", r.get("MSG_TYP_TXT"));
		putStr(d, "onBerth", r.get("ON_BRTH_IND"));
		putStr(d, "stat5Code", r.get("STAT5_CD_TXT"));
		putStr(d, "source", r.get("SRC_TXT"));
		putStr(d, "stationId", r.get("STN_ID_TXT"));
		putInt(d, "tonCargo", r.get("TON_CRGO_NBR"));
		putInt(d, "zoneId", r.get("ZONE_ID_NBR"));

		return d;
	}

	private void putStr(Map<String, Object> d, String k, Object v) { if (v != null) d.put(k, v.toString()); }
	private void putInt(Map<String, Object> d, String k, Object v) { if (v instanceof Number) d.put(k, ((Number) v).intValue()); }
	private void putLong(Map<String, Object> d, String k, Object v) { if (v instanceof Number) d.put(k, ((Number) v).longValue()); }
	private void putDouble(Map<String, Object> d, String k, Object v) { if (v instanceof Number) d.put(k, ((Number) v).doubleValue()); }
	private void putDate(Map<String, Object> d, String k, Object v) { if (v instanceof java.util.Date) d.put(k, ((java.util.Date) v).getTime()); }
}
