import sys
import traceback

try:
    from visualizer import app
    print("App imported successfully")
    print(f"App server: {app.server}")
    print("Starting app in debug mode...")
    app.run(debug=True, port=8051, host='0.0.0.0')
except Exception as e:
    print(f"Error occurred: {e}")
    traceback.print_exc()
    sys.exit(1)
