package git.ieatsocks.buffer;

public interface DirectWriteBuffer extends WriteBuffer
{
    void write(byte[] data);
}
