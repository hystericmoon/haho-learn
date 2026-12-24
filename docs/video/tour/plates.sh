# phone-on-the-beach pictures, 2 per scene; safe to run again, finished ones are skipped
P=${P:-../bl/v/bin/python}
for st in beach learn studio ngaji stiker ortu end; do $P film.py plate $($P -c "
import json;d=json.load(open('scenes.json'));print(*[k+'.'+x for k,v in d.items() if v['set']=='$st' for x in 'ab'])"); done; echo ALLDONE
