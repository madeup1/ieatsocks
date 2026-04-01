package git.ieatsocks.operation;

import git.ieatsocks.buffer.WriteBuffer;

public interface Writable<T>
{
    void write(WriteBuffer buffer, T value);
}
