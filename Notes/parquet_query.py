"""
Parquet文件交互式SQL查询工具
使用方法: python parquet_query.py <parquet文件路径>
"""

import sys
import duckdb

def main():
    if len(sys.argv) < 2:
        print("用法: python parquet_query.py <parquet文件路径>")
        print("示例: python parquet_query.py part-00000.snappy.parquet")
        sys.exit(1)

    parquet_file = sys.argv[1]

    # 创建DuckDB连接
    conn = duckdb.connect()

    # 将parquet文件注册为表 "data"
    try:
        conn.execute(f"CREATE VIEW data AS SELECT * FROM read_parquet('{parquet_file}')")
        print(f"已加载文件: {parquet_file}")
        print("数据已注册为表 'data'")
        print()

        # 显示表结构
        print("=== 表结构 ===")
        schema = conn.execute("DESCRIBE data").fetchall()
        for col in schema:
            print(f"  {col[0]}: {col[1]}")
        print()

        # 显示行数
        row_count = conn.execute("SELECT COUNT(*) FROM data").fetchone()[0]
        print(f"总行数: {row_count}")
        print()

        # 显示前5行预览
        print("=== 数据预览 (前5行) ===")
        preview = conn.execute("SELECT * FROM data LIMIT 5").fetchdf()
        print(preview.to_string())
        print()

    except Exception as e:
        print(f"加载文件失败: {e}")
        sys.exit(1)

    print("=" * 50)
    print("输入SQL查询 (表名为 'data')")
    print("输入 'exit' 或 'quit' 退出")
    print("输入 'schema' 查看表结构")
    print("输入 'sample' 查看示例数据")
    print("=" * 50)
    print()

    # 交互式查询循环
    while True:
        try:
            query = input("SQL> ").strip()

            if not query:
                continue

            if query.lower() in ('exit', 'quit', 'q'):
                print("再见!")
                break

            if query.lower() == 'schema':
                schema = conn.execute("DESCRIBE data").fetchall()
                for col in schema:
                    print(f"  {col[0]}: {col[1]}")
                continue

            if query.lower() == 'sample':
                result = conn.execute("SELECT * FROM data LIMIT 10").fetchdf()
                print(result.to_string())
                continue

            # 执行SQL查询
            result = conn.execute(query).fetchdf()
            print(result.to_string())
            print(f"\n({len(result)} 行)")
            print()

        except KeyboardInterrupt:
            print("\n再见!")
            break
        except Exception as e:
            print(f"查询错误: {e}")
            print()

if __name__ == "__main__":
    main()
