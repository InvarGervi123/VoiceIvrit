"""Desktop smoke test of the same model and sherpa-onnx version as the APK."""
import pathlib
import time
import numpy as np
import sherpa_onnx

root = pathlib.Path(__file__).resolve().parents[1] / "app/src/main/assets/model"
r = sherpa_onnx.OnlineRecognizer.from_transducer(
    tokens=str(root/"tokens.txt"), encoder=str(root/"encoder.int8.onnx"),
    decoder=str(root/"decoder.int8.onnx"), joiner=str(root/"joiner.int8.onnx"),
    model_type="zipformer2", num_threads=4, sample_rate=16000,
    feature_dim=80, enable_endpoint_detection=True,
    rule1_min_trailing_silence=2.4, rule2_min_trailing_silence=1.4,
    rule3_min_utterance_length=20.0)
s = r.create_stream()
resets = 0
start = time.monotonic()
for _ in range(600):
    s.accept_waveform(16000,np.zeros(1600,dtype=np.float32))
    while r.is_ready(s):
        r.decode_stream(s)
    assert not r.get_result(s).strip(), "Unexpected text during silence"
    if r.is_endpoint(s):
        r.reset(s)
        resets += 1
s.accept_waveform(16000,np.zeros(25600,dtype=np.float32))
s.input_finished()
while r.is_ready(s):
    r.decode_stream(s)
assert not r.get_result(s).strip()
assert resets > 0, "Endpoint detection was not exercised"
print(f"PASS: 60 seconds silence, {resets} endpoint resets, final flush, no phantom words, {time.monotonic()-start:.2f}s inference on desktop")
