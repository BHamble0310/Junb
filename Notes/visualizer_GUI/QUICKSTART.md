# Quick Start Guide

## Installation (5 minutes)

### 1. Install Dependencies
```bash
pip install -r requirements.txt
```

### 2. Verify Configuration
Check that these files exist:
- `config/git_config.ini` - Git credentials (encrypted)
- `config/secret.key` - Encryption key

### 3. Verify Database
Ensure MySQL is running with database `service_dao`:
```bash
mysql -u root -p
> SHOW DATABASES;
> USE service_dao;
> SHOW TABLES;
```

## Usage

### Start Web Application
```bash
python visualizer.py
```
Then open: http://localhost:8051

### Run Data Pipeline
```bash
# Run once
python auto_git_pull.py

# Run with daily scheduler (03:00)
python auto_git_pull.py --schedule
```

## First Query

1. Open http://localhost:8051
2. Enter table name (e.g., `dw_junbo.dim_user`)
3. Select direction: Upstream or Downstream
4. Set depth: 1-10 (start with 3)
5. Click "Query Lineage"
6. Click nodes to view details
7. Try different layouts

## Common Issues

### Port 8051 Already in Use
```bash
# Windows: Find and kill process
netstat -ano | findstr :8051
taskkill /PID <pid> /F

# Or change port in config/git_config.ini
[web]
port = 8052
```

### Database Connection Failed
```bash
# Check MySQL is running
mysql -u root -p

# Update credentials in config/git_config.ini
[database]
host = localhost
user = root
password = your_password
database = service_dao
```

### Git Sync Failed
- Check network connectivity to git.gzjunbo.net
- Verify credentials in config/git_config.ini
- Check log/vg.log for details

## File Structure

```
visualizer_GUI/
├── src/                    # New modular code
├── config/                 # Configuration (preserved)
├── log/                    # Logs (auto-created)
├── my_local_repo/          # Git repos (auto-created)
├── visualizer.py           # Web app entry
├── auto_git_pull.py        # Pipeline entry
└── requirements.txt        # Dependencies
```

## Key Features

### Web Application
- **Query**: Upstream/downstream lineage (1-50 levels)
- **Layouts**: COSE, Grid, Circle, Breadth-First
- **Colors**: Green (start), Blue (upstream), Orange (downstream), Red (selected)
- **Cache**: 30-minute TTL, auto-preload, manual clear

### Pipeline
- **Git Sync**: 9 repos, 3 retries, exponential backoff
- **Extraction**: Service-DAO + Lineage, multi-threaded
- **Schedule**: Daily at 03:00, run on startup

## Next Steps

1. ✅ Run web application
2. ✅ Test a query
3. ✅ Run pipeline once
4. ✅ Check logs (log/vg.log)
5. ✅ Review README_NEW.md for details
6. ✅ Set up scheduled pipeline (optional)

## Support

- **Logs**: Check `log/vg.log` for errors
- **Documentation**: See `README_NEW.md` and `CLAUDE.md`
- **Implementation**: See `IMPLEMENTATION_SUMMARY.md`

## Performance Tips

1. Start with small depth (1-3 levels)
2. Use cache for repeated queries
3. Clear cache if data seems stale
4. Check query statistics for performance
5. Monitor log file size (auto-rotates at 10MB)

## Compatibility

✅ Same database structure
✅ Same configuration files
✅ Same entry points
✅ Same port (8051)
✅ Same log location

**No migration needed - just install and run!**
