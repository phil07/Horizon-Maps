# The outlines in TomTomCover.kt: the countries missing from TomTom's routing coverage list, from Natural Earth (ne50.json = ne_50m_admin_0_countries.geojson).
import json,sys
from shapely.geometry import shape,Point,Polygon,MultiPolygon
from shapely.ops import unary_union
g=json.load(open('ne50.json'))['features']
want={'CN','JP','KR','KP','PS','SJ'}
def cc(f): return f['properties']['ISO_A2_EH']
mine=[(f,shape(f['geometry']).buffer(0)) for f in g if cc(f) in want]
oth=unary_union([shape(f['geometry']).buffer(0) for f in g if cc(f) not in want and shape(f['geometry']).distance(unary_union([m[1] for m in mine]))<1])
sj=[p for f in g if cc(f)=='NO' for p in getattr(shape(f['geometry']),'geoms',[]) if p.centroid.y>74]
u=unary_union([m[1].buffer(0.15) for m in mine]+[p.buffer(0.3) for p in sj]).difference(oth).buffer(0)
u=u.simplify(0.025).buffer(0)
ps=[Polygon(p.exterior) for p in u.geoms if p.area>0.02]
rings=[]
for p in ps:
    c=[(round(x*100),round(y*100)) for x,y in p.simplify(0.15 if p.centroid.y>74 else 0.025).exterior.coords[:-1]]
    rings.append(c)
def enc(c):
    o=[];px=py=0
    for x,y in c: o+= [y-py,x-px]; px,py=x,y
    return ' '.join(map(str,o))
s='|'.join(enc(c) for c in rings)
print(len(rings),sum(map(len,rings)),len(s)); open('rings.txt','w').write(s)
