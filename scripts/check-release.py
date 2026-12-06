"""Run the existing M8 suite through the packaged reverse proxy."""
import runpy, pathlib, os, urllib.request
origin='http://127.0.0.1:'+os.environ.get('REVIEWTRACE_PORT','8090')
with urllib.request.urlopen(origin,timeout=15) as r:
    assert r.status==200 and b'<html' in r.read().lower()
with urllib.request.urlopen(origin+'/api/v1/health',timeout=15) as r:
    assert r.status==200
suite=runpy.run_path(str(pathlib.Path(__file__).with_name('check-m8.py')))
suite['main'].__globals__['BASE']=origin+'/api/v1'
suite['main']()
print('Release proxy and API smoke checks passed')
