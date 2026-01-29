import os

BASE_DIR = r"D:\IdeaProjects\dw-scope-mcn"

TARGET_FILES = [
    "DwAnalyticsApp.scala",
    "ScopeMcnMaterialTable.scala",
    "ScopeMcnOrderStat.scala",
    "ScopeMcnXingTuETL.scala",
    "ScopeStarInfoWideTable.scala",
    "ScopeKuaiShouStarFullLinkDi.scala",
    "ScopeKuaiShouStarOrderWideTable.scala",
    "ScopeMcnFullLinkConversionDi.scala",
    "ScopeKuaiShouStarDi.scala",
    "ScopeMcnXingTuQuickTaskLiveTaskETL.scala",
    "AdsBiMcnAnchorCommercialStatsDi.scala",
    "ScopeAnalystsMcnMediaDataAgg.scala",
    "AdsJunBoDouYinLittleYellowCarIncomeDi.scala"
]

OUTPUT_FILE = r"D:\IdeaProjects\dw-scope-mcn\Combined.scala"

found_files = {}

# ===== 递归查找 =====
for root, dirs, files in os.walk(BASE_DIR):
    for f in files:
        if f in TARGET_FILES:
            found_files[f] = os.path.join(root, f)

with open(OUTPUT_FILE, "w", encoding="utf-8") as out:
    for name in TARGET_FILES:
        if name in found_files:
            path = found_files[name]
            out.write(f"// ================== {name} ==================\n")
            with open(path, "r", encoding="utf-8") as src:
                out.write(src.read())
                out.write("\n\n")
        else:
            out.write(f"// !!! File Not Found: {name}\n\n")

print("完成，输出文件：", OUTPUT_FILE)
