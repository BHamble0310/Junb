"""
测试边点击回调的诊断脚本
"""
import sys
import io
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

def test_callback_logic():
    """测试回调逻辑"""
    print("="*60)
    print("测试边点击回调逻辑")
    print("="*60)

    # 模拟不同的触发场景
    test_cases = [
        {
            'name': '场景1: 点击节点',
            'triggered_prop': 'lineage-graph.tapNodeData',
            'node_data': {'id': 'table_a', 'label': 'table_a'},
            'edge_data': None
        },
        {
            'name': '场景2: 点击边',
            'triggered_prop': 'lineage-graph.tapEdgeData',
            'node_data': {'id': 'table_a', 'label': 'table_a'},  # 保留之前的值
            'edge_data': {'source': 'table_a', 'target': 'table_b', 'source_file': 'test.scala'}
        },
        {
            'name': '场景3: 先点击节点，再点击边',
            'triggered_prop': 'lineage-graph.tapEdgeData',
            'node_data': {'id': 'table_a', 'label': 'table_a'},  # 之前点击节点的数据
            'edge_data': {'source': 'table_b', 'target': 'table_c', 'source_file': 'test2.scala'}
        },
        {
            'name': '场景4: 先点击边，再点击节点',
            'triggered_prop': 'lineage-graph.tapNodeData',
            'node_data': {'id': 'table_c', 'label': 'table_c'},
            'edge_data': {'source': 'table_b', 'target': 'table_c', 'source_file': 'test2.scala'}  # 之前点击边的数据
        }
    ]

    for test in test_cases:
        print(f"\n{test['name']}")
        print("-" * 60)
        print(f"触发属性: {test['triggered_prop']}")
        print(f"node_data: {test['node_data']}")
        print(f"edge_data: {test['edge_data']}")

        # 判断逻辑
        if 'tapEdgeData' in test['triggered_prop']:
            if test['edge_data']:
                print(f"✓ 正确: 显示边信息 - {test['edge_data']['source']} -> {test['edge_data']['target']}")
            else:
                print("✗ 错误: 边数据为空")
        elif 'tapNodeData' in test['triggered_prop']:
            if test['node_data']:
                print(f"✓ 正确: 显示节点信息 - {test['node_data']['id']}")
            else:
                print("✗ 错误: 节点数据为空")
        else:
            print("✗ 错误: 未知触发类型")

    print("\n" + "="*60)
    print("测试完成")
    print("="*60)

    print("\n关键点:")
    print("1. 使用 'tapEdgeData' in triggered_prop 判断是否点击边")
    print("2. 使用 'tapNodeData' in triggered_prop 判断是否点击节点")
    print("3. 不能只依赖 node_data 或 edge_data 是否为 None")
    print("4. 因为之前点击的数据会保留，必须检查 triggered_prop")

if __name__ == '__main__':
    test_callback_logic()
