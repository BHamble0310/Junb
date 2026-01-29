"""
测试图表显示问题的诊断脚本
"""
import sys
import io
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

import pymysql
from pymysql.cursors import DictCursor

def test_database_connection():
    """测试数据库连接和数据"""
    db_config = {
        'host': 'localhost',
        'user': 'root',
        'password': 'root',
        'database': 'service_dao'
    }

    try:
        conn = pymysql.connect(**db_config, cursorclass=DictCursor)
        with conn.cursor() as cursor:
            # 检查表是否存在
            cursor.execute("SHOW TABLES LIKE 'table_lineage_scala'")
            result = cursor.fetchone()
            if not result:
                print("❌ 表 table_lineage_scala 不存在")
                return False

            print("✅ 表 table_lineage_scala 存在")

            # 检查数据量
            cursor.execute("SELECT COUNT(*) as count FROM table_lineage_scala")
            count = cursor.fetchone()['count']
            print(f"✅ 表中有 {count} 条血缘数据")

            # 检查示例数据
            cursor.execute("""
                SELECT upstream_table, downstream_table, source_file
                FROM table_lineage_scala
                WHERE upstream_table != '' AND downstream_table != ''
                LIMIT 5
            """)
            samples = cursor.fetchall()
            print(f"\n示例数据（前5条）：")
            for i, row in enumerate(samples, 1):
                print(f"  {i}. {row['upstream_table']} -> {row['downstream_table']}")
                print(f"     源文件: {row['source_file']}")

            # 检查是否有空表名
            cursor.execute("""
                SELECT COUNT(*) as count
                FROM table_lineage_scala
                WHERE upstream_table = '' OR downstream_table = ''
            """)
            empty_count = cursor.fetchone()['count']
            if empty_count > 0:
                print(f"\n⚠️  警告: 有 {empty_count} 条记录包含空表名")

            return True

    except Exception as e:
        print(f"❌ 数据库连接失败: {e}")
        return False
    finally:
        if conn:
            conn.close()


def test_graph_elements():
    """测试图表元素生成"""
    print("\n" + "="*60)
    print("测试图表元素生成")
    print("="*60)

    # 模拟血缘数据
    lineage_data = [
        {'upstream_table': 'table_a', 'downstream_table': 'table_b', 'source_file': 'test.scala'},
        {'upstream_table': 'table_b', 'downstream_table': 'table_c', 'source_file': 'test.scala'},
    ]

    try:
        from src.web.components.graph import build_graph_elements
        elements = build_graph_elements(lineage_data, 'table_a', 'downstream')

        print(f"✅ 成功生成 {len(elements)} 个图表元素")
        print(f"\n元素详情：")
        for elem in elements:
            if 'source' in elem['data']:
                print(f"  边: {elem['data']['source']} -> {elem['data']['target']}")
            else:
                print(f"  节点: {elem['data']['id']} (颜色: {elem['data'].get('color', 'N/A')})")

        return True
    except Exception as e:
        print(f"❌ 图表元素生成失败: {e}")
        import traceback
        traceback.print_exc()
        return False


def check_cytoscape_installation():
    """检查Cytoscape是否正确安装"""
    print("\n" + "="*60)
    print("检查依赖包")
    print("="*60)

    try:
        import dash_cytoscape
        print(f"✅ dash_cytoscape 已安装 (版本: {dash_cytoscape.__version__})")
    except ImportError:
        print("❌ dash_cytoscape 未安装")
        print("   请运行: pip install dash-cytoscape")
        return False

    try:
        import dash
        print(f"✅ dash 已安装 (版本: {dash.__version__})")
    except ImportError:
        print("❌ dash 未安装")
        return False

    return True


if __name__ == "__main__":
    print("="*60)
    print("数据血缘可视化系统 - 图表显示诊断")
    print("="*60)

    # 1. 检查依赖
    if not check_cytoscape_installation():
        print("\n❌ 依赖检查失败，请先安装缺失的包")
        exit(1)

    # 2. 检查数据库
    print("\n" + "="*60)
    print("检查数据库连接和数据")
    print("="*60)
    if not test_database_connection():
        print("\n❌ 数据库检查失败")
        exit(1)

    # 3. 测试图表生成
    if not test_graph_elements():
        print("\n❌ 图表元素生成失败")
        exit(1)

    print("\n" + "="*60)
    print("✅ 所有检查通过！")
    print("="*60)
    print("\n如果图表仍然不显示，请检查：")
    print("1. 浏览器控制台是否有JavaScript错误")
    print("2. 浏览器是否支持Cytoscape（建议使用Chrome/Firefox）")
    print("3. 网络请求是否正常（F12 -> Network标签）")
    print("4. 尝试清除浏览器缓存并刷新页面")
