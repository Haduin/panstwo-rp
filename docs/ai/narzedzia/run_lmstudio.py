"""Jednorazowy test: prompt -> LM Studio (API zgodne z OpenAI), odpowiedź wymuszona schematem JSON.
Użycie: python3 -I docs/ai/narzedzia/run_lmstudio.py <model> <prompt.txt> <schema.json> <out.json>"""
import json, sys, time, urllib.request

model, prompt_path, schema_path, out_path = sys.argv[1:5]
schema = json.load(open(schema_path))
schema.pop("$schema", None)
body = {
    "model": model,
    "temperature": 0.2,
    "max_tokens": 16384,
    "messages": [{"role": "user", "content": open(prompt_path).read()}],
    "response_format": {"type": "json_schema", "json_schema": {"name": "analiza", "strict": True, "schema": schema}},
}
req = urllib.request.Request("http://localhost:1234/v1/chat/completions", json.dumps(body).encode(),
                             {"Content-Type": "application/json"})
start = time.time()
resp = json.load(urllib.request.urlopen(req, timeout=3600))
elapsed = round(time.time() - start, 1)
msg = resp["choices"][0]["message"]
json.dump({"model": resp.get("model"), "elapsed_s": elapsed, "usage": resp.get("usage"),
           "finish_reason": resp["choices"][0].get("finish_reason"),
           "response_raw": msg.get("content"), "reasoning": msg.get("reasoning_content") or msg.get("reasoning")},
          open(out_path, "w"), ensure_ascii=False, indent=2)
print(elapsed, "s", resp.get("usage"), resp["choices"][0].get("finish_reason"))
json.loads(msg["content"])  # rzuci wyjątek, gdy odpowiedź nie jest poprawnym JSON-em
print("JSON OK")
