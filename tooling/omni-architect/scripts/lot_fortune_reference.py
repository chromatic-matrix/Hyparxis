#!/usr/bin/env python3
"""Proof-of-concept mathematical method from reviewed Brennan page; method is not universal.
Not an ephemeris; requires source-verified longitude input and independently determined sect.
"""
def lot_fortune(asc, sun, moon, sect):
    assert sect in ('day','night'), sect
    assert all(0 <= v < 360 for v in (asc,sun,moon))
    return (asc + (moon - sun if sect=='day' else sun - moon)) % 360
if __name__=='__main__':
 assert lot_fortune(120,50,130,'day') == 200
 assert lot_fortune(120,50,130,'night') == 40
 assert lot_fortune(10,350,20,'day') == 40
 print('PASS: arc direction, day/night inversion and circular normalization; source Brennan, PDF page 540, printed p.513')
