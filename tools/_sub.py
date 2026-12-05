import io
def sub(path, pairs):
    s = io.open(path, encoding="utf-8", newline="").read()
    crlf = "\r\n" in s
    for a, b in pairs:
        if crlf:
            a = a.replace("\r\n", "\n").replace("\n", "\r\n"); b = b.replace("\r\n", "\n").replace("\n", "\r\n")
        assert a in s, (path, a[:60])
        s = s.replace(a, b, 1)
    io.open(path, "w", encoding="utf-8", newline="").write(s)
