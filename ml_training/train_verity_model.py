"""
Verity On-Device TFLite Fake News Classifier Training Script
------------------------------------------------------------
Trains a lightweight 3-class text classification model on any CSV with columns:
    text,label
where label is:
    0 -> FABRICATED / FALSE
    1 -> MISLEADING / UNVERIFIED
    2 -> VERIFIED

Outputs:
    verity_model.tflite
    vocab.json

Copy both generated files into:
    app/src/main/assets/
"""

import argparse
import json
import os
import re
import numpy as np
import pandas as pd
import tensorflow as tf
from tensorflow.keras import layers

MAX_VOCAB_SIZE = 10000
MAX_SEQ_LEN = 128
EMBEDDING_DIM = 64
EPOCHS = 12
BATCH_SIZE = 32


def normalize_text(text: str) -> str:
    text = str(text).lower()
    text = re.sub(r"https?://\S+", " <url> ", text)
    text = re.sub(r"[^a-z0-9\s<>]", " ", text)
    text = re.sub(r"\s+", " ", text).strip()
    return text


def build_vocab(texts, max_vocab_size=MAX_VOCAB_SIZE):
    freq = {}
    for t in texts:
        for tok in normalize_text(t).split():
            freq[tok] = freq.get(tok, 0) + 1
    sorted_tokens = sorted(freq.items(), key=lambda x: (-x[1], x[0]))
    vocab = {"<pad>": 0, "<unk>": 1}
    for tok, _ in sorted_tokens[: max_vocab_size - 2]:
        vocab[tok] = len(vocab)
    return vocab


def encode_texts(texts, vocab, max_len=MAX_SEQ_LEN):
    matrix = np.zeros((len(texts), max_len), dtype=np.float32)
    unk_id = vocab["<unk>"]
    for i, t in enumerate(texts):
        tokens = normalize_text(t).split()[:max_len]
        for j, tok in enumerate(tokens):
            matrix[i, j] = float(vocab.get(tok, unk_id))
    return matrix


def create_demo_dataframe():
    rows = [
        ("URGENT share before deleted! Doctors furious miracle cure overnight!", 0),
        ("Government confirms routine bridge inspection scheduled for Sunday morning.", 2),
        ("SHOCKING leak proves banks freezing all accounts tonight!!", 0),
        ("Study in Nature finds correlation in small sample, authors caution further trials needed.", 1),
        ("Video from 2016 storm shared with caption claiming it happened today.", 1),
        ("Peer-reviewed clinical trial published in Lancet shows 15% improvement.", 2),
        ("Send your bank PIN to claim free government stimulus grant today!", 0),
        ("Central bank published quarterly monetary policy minutes on official website.", 2),
        ("Out-of-context chart omits population adjustment to exaggerate increase.", 1),
        ("World Health Organization releases updated seasonal vaccination guidance.", 2),
    ]
    return pd.DataFrame(rows * 12, columns=["text", "label"])


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--csv", type=str, default="", help="Path to CSV with text,label columns")
    parser.add_argument("--out", type=str, default=".", help="Output directory")
    args = parser.parse_args()

    if args.csv and os.path.exists(args.csv):
        df = pd.read_csv(args.csv).dropna(subset=["text", "label"])
    else:
        print("No CSV provided; generating synthetic starter dataset for demo training...")
        df = create_demo_dataframe()

    df = df.sample(frac=1.0, random_state=42).reset_index(drop=True)
    texts = df["text"].astype(str).tolist()
    labels = df["label"].astype(int).to_numpy()

    vocab = build_vocab(texts)
    x = encode_texts(texts, vocab)

    split = max(1, int(0.85 * len(x)))
    x_train, x_val = x[:split], x[split:]
    y_train, y_val = labels[:split], labels[split:]

    model = tf.keras.Sequential([
        layers.Input(shape=(MAX_SEQ_LEN,), dtype=tf.float32),
        layers.Embedding(input_dim=len(vocab), output_dim=EMBEDDING_DIM),
        layers.GlobalAveragePooling1D(),
        layers.Dense(64, activation="relu"),
        layers.Dropout(0.3),
        layers.Dense(3, activation="softmax"),
    ])

    model.compile(
        optimizer="adam",
        loss="sparse_categorical_crossentropy",
        metrics=["accuracy"],
    )

    model.fit(
        x_train,
        y_train,
        validation_data=(x_val, y_val) if len(x_val) > 0 else None,
        epochs=EPOCHS,
        batch_size=BATCH_SIZE,
        verbose=2,
    )

    os.makedirs(args.out, exist_ok=True)
    tflite_path = os.path.join(args.out, "verity_model.tflite")
    vocab_path = os.path.join(args.out, "vocab.json")

    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    tflite_model = converter.convert()
    with open(tflite_path, "wb") as f:
        f.write(tflite_model)

    with open(vocab_path, "w", encoding="utf-8") as f:
        json.dump(vocab, f, ensure_ascii=False)

    print(f"Exported {tflite_path} and {vocab_path} (vocab size={len(vocab)})")


if __name__ == "__main__":
    main()
