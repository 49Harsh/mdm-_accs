import struct
import zlib
import os

def create_png(width, height, r, g, b):
    """Create a simple solid-color PNG file."""
    def chunk(chunk_type, data):
        c = chunk_type + data
        crc = struct.pack('>I', zlib.crc32(c) & 0xFFFFFFFF)
        return struct.pack('>I', len(data)) + c + crc

    header = b'\x89PNG\r\n\x1a\n'
    ihdr = chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 2, 0, 0, 0))

    raw = b''
    for y in range(height):
        raw += b'\x00'  # filter byte
        for x in range(width):
            raw += bytes([r, g, b])

    idat = chunk(b'IDAT', zlib.compress(raw))
    iend = chunk(b'IEND', b'')
    return header + ihdr + idat + iend

# Purple color: #6C63FF = (108, 99, 255)
sizes = {
    'mipmap-mdpi': 48,
    'mipmap-hdpi': 72,
    'mipmap-xhdpi': 96,
    'mipmap-xxhdpi': 144,
}

for folder, size in sizes.items():
    path = f'app/src/main/res/{folder}'
    os.makedirs(path, exist_ok=True)
    png_data = create_png(size, size, 108, 99, 255)
    filepath = os.path.join(path, 'ic_launcher.png')
    with open(filepath, 'wb') as f:
        f.write(png_data)
    print(f'Created {filepath} ({size}x{size})')

print('All icons generated!')
