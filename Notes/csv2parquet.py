import pandas as pd

# 1. 读取CSV文件（替换为你的CSV路径）
csv_path = "D:\\Notes\\deleted.csv"  # 输入CSV文件路径
df = pd.read_csv(csv_path)

# 2. 写入Parquet文件（替换为目标Parquet路径）
parquet_path = "dim_device_info.parquet"  # 输出Parquet文件路径
# 若用pyarrow引擎，指定engine="pyarrow"；若用fastparquet，指定engine="fastparquet"
df.to_parquet(parquet_path, engine="pyarrow", index=False)  # index=False：不保留行索引

print(f"转换完成！Parquet文件已保存至：{parquet_path}")